import { useState } from 'react'
import type { SessionApi } from '../../domain/ports'
import { canAssist, statsOf, TEAM_NAMES, type Match, type Participant, type Session, type Team } from '../../domain/session'

interface Props {
  code: string
  player: Participant
  team: Team
  match: Match
  api: SessionApi
  onChanged: (session: Session) => void
  onClose: () => void
}

/** Painel para registrar ou desfazer os lances de um jogador. */
export function PlayerSheet({ code, player, team, match, api, onChanged, onClose }: Props) {
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const { goals, assists } = statsOf(match, player.number)
  const assistAllowed = canAssist(match, team, player.number)
  const lastGoal = match.goals.findLast((goal) => goal.scorer === player.number)
  const lastAssist = match.goals.findLast((goal) => goal.assistant === player.number)

  async function save(action: () => Promise<Session>) {
    setSaving(true)
    setError('')
    try {
      onChanged(await action())
      onClose()
    } catch (failure) {
      setError((failure as Error).message)
      setSaving(false)
    }
  }

  return (
    <div className="backdrop" onClick={onClose}>
      <div
        className="sheet"
        role="dialog"
        aria-modal="true"
        aria-label={`Lances de ${player.nickname}`}
        onClick={(event) => event.stopPropagation()}
        onKeyDown={(event) => event.key === 'Escape' && onClose()}
      >
        <header>
          <span className={`shirt big ${team}`} aria-hidden="true">
            {Array.from(player.nickname)[0].toUpperCase()}
          </span>
          <div>
            <h2>{player.nickname}</h2>
            <p>
              Time {TEAM_NAMES[team]} · Gols: {goals} · Assistências: {assists}
            </p>
          </div>
        </header>

        <div className="actions">
          <button
            autoFocus
            disabled={saving || match.goalLimitReached}
            onClick={() => save(() => api.addGoal(code, player.number))}
          >
            <span aria-hidden="true">⚽ </span>Marcar gol
          </button>
          <button
            className="secondary"
            disabled={saving || !assistAllowed}
            onClick={() => save(() => api.addAssist(code, player.number))}
          >
            <span aria-hidden="true">👟 </span>Marcar assistência
          </button>
        </div>
        {match.goalLimitReached && <p className="hint">Limite de gols atingido.</p>}
        {!assistAllowed &&<p className="hint">A assistência é marcada depois do gol de um colega.</p>}

        {(lastGoal || lastAssist) && (
          <div className="actions">
            {lastGoal && (
              <button className="ghost" disabled={saving} onClick={() => save(() => api.removeGoal(code, lastGoal.id))}>
                Desfazer gol
              </button>
            )}
            {lastAssist && (
              <button
                className="ghost"
                disabled={saving}
                onClick={() => save(() => api.removeAssist(code, lastAssist.id))}
              >
                Desfazer assistência
              </button>
            )}
          </div>
        )}
        {error && <p role="alert">{error}</p>}
        <button className="ghost" onClick={onClose}>
          Fechar
        </button>
      </div>
    </div>
  )
}
