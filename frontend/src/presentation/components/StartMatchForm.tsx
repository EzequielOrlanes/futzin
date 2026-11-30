import { useState, type FormEvent } from 'react'
import type { SessionApi } from '../../domain/ports'
import { DEFAULT_MATCH_MINUTES, MAX_GOAL_LIMIT, MAX_MATCH_MINUTES, type Session } from '../../domain/session'
import { TeamSizeSelect } from './TeamSizeSelect'

interface Props {
  session: Session
  api: SessionApi
  onStarted: (session: Session) => void
}

/** Controles do anfitrião entre uma partida e outra. */
export function StartMatchForm({ session, api, onStarted }: Props) {
  // Repete as escolhas da última partida.
  const [minutes, setMinutes] = useState(() =>
    String(session.match ? session.match.durationSeconds / 60 : DEFAULT_MATCH_MINUTES),
  )
  const [goalLimit, setGoalLimit] = useState(() => String(session.match?.goalLimit ?? ''))
  const [starting, setStarting] = useState(false)
  const [error, setError] = useState('')

  if (session.match && !session.match.finished) {
    return null
  }

  const missing = session.teamSize * 2 - session.red.length - session.blue.length
  const hasEmptyTeam = session.red.length === 0 || session.blue.length === 0

  async function save(action: () => Promise<Session>) {
    setStarting(true)
    setError('')
    try {
      onStarted(await action())
    } catch (failure) {
      setError((failure as Error).message)
    }
    setStarting(false)
  }

  function start(event: FormEvent) {
    event.preventDefault()
    void save(() => api.startMatch(session.code, Number(minutes), goalLimit ? Number(goalLimit) : undefined))
  }

  return (
    <form className="card" onSubmit={start}>
      <TeamSizeSelect
        value={session.teamSize}
        disabled={starting}
        onChange={(size) => void save(() => api.changeTeamSize(session.code, size))}
      />
      <label>
        Duração (minutos)
        <input
          type="number"
          inputMode="numeric"
          min={1}
          max={MAX_MATCH_MINUTES}
          required
          value={minutes}
          onChange={(event) => setMinutes(event.target.value)}
        />
      </label>
      <label>
        Limite de gols (opcional)
        <input
          type="number"
          inputMode="numeric"
          min={1}
          max={MAX_GOAL_LIMIT}
          placeholder="Sem limite"
          value={goalLimit}
          onChange={(event) => setGoalLimit(event.target.value)}
        />
      </label>
      {hasEmptyTeam ? (
        <p className="warning">Cada time precisa de pelo menos 1 jogador.</p>
      ) : (
        missing > 0 && (
          <p className="warning">
            {missing === 1 ? 'Falta 1 jogador' : `Faltam ${missing} jogadores`}. Dá para iniciar mesmo assim.
          </p>
        )
      )}
      {error && <p role="alert">{error}</p>}
      <button disabled={starting || hasEmptyTeam}>Iniciar partida</button>
    </form>
  )
}
