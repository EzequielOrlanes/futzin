import { useState, type FormEvent } from 'react'
import type { Notifications, SessionApi, SessionFeed } from '../../domain/ports'
import {
  canEdit,
  findYourSpot,
  NICKNAME_MAX_LENGTH,
  TEAM_NAMES,
  type Session,
  type Spot,
} from '../../domain/session'
import { EndMatchButton } from '../components/EndMatchButton'
import { Field } from '../components/Field'
import { GoalFeed } from '../components/GoalFeed'
import { Invite } from '../components/Invite'
import { NotificationButton } from '../components/NotificationButton'
import { PlayerSheet } from '../components/PlayerSheet'
import { RotationSummary } from '../components/RotationSummary'
import { Scoreboard } from '../components/Scoreboard'
import { StartMatchForm } from '../components/StartMatchForm'
import { useSession } from '../useSession'

interface Props {
  code: string
  api: SessionApi
  feed: SessionFeed
  notifications: Notifications
  publicUrl: string
  navigate: (path: string) => void
}

export function SessionScreen({ code, api, feed, notifications, publicUrl, navigate }: Props) {
  const { session, error, replace } = useSession(feed, code)
  const [selected, setSelected] = useState<number>()

  if (error?.kind === 'not-found') {
    return (
      <main>
        <h1>Sessão não encontrada</h1>
        <p>Confira o código {code} com quem criou a partida.</p>
        <button onClick={() => navigate('/')}>Voltar ao início</button>
      </main>
    )
  }

  if (!session) {
    return (
      <main>
        <p role="status" className="loading">
          {error ? `${error.message}. Tentando de novo…` : 'Carregando…'}
        </p>
      </main>
    )
  }

  const spot = findYourSpot(session)
  const mustJoin = !spot && !session.youAreHost
  const match = session.match
  const playing = match && !match.finished ? match : undefined
  const selectedTeam = session.red.some((player) => player.number === selected) ? 'red' : 'blue'
  const selectedPlayer = session[selectedTeam].find((player) => player.number === selected)

  return (
    <main>
      <header className="topbar">
        <h1>
          <span aria-hidden="true">⚽ </span>futzin
        </h1>
        <span className="chip">{session.code}</span>
      </header>
      {error && <p role="status" className="warning">Sem conexão. Tentando de novo…</p>}
      {mustJoin && <JoinForm code={code} api={api} onJoined={replace} />}
      {match && <Scoreboard match={match} />}
      {spot && <YourSpot spot={spot} />}
      {!mustJoin && <NotificationButton code={code} notifications={notifications} />}
      {match?.finished && <RotationSummary session={session} match={match} />}
      {session.youAreHost && playing && (
        <EndMatchButton code={code} api={api} onEnded={replace} goalLimitReached={playing.goalLimitReached} />
      )}
      {!session.youAreHost && playing?.goalLimitReached && (
        <p role="status" className="warning">
          Limite de gols atingido. Aguardando o anfitrião encerrar a partida.
        </p>
      )}
      {session.youAreHost && <StartMatchForm session={session} api={api} onStarted={replace} />}
      {session.youAreHost && !match && <Invite publicUrl={publicUrl} code={session.code} />}
      <Field
        red={session.red}
        blue={session.blue}
        teamSize={session.teamSize}
        match={match}
        canSelect={playing ? (player) => canEdit(session, player.number) : undefined}
        onSelect={(player) => setSelected(player.number)}
      />
      {playing && (
        <p className="hint">
          {session.youAreHost
            ? 'Toque em um jogador para marcar gol ou assistência.'
            : spot?.kind === 'team' && 'Toque em você para marcar gol ou assistência.'}
        </p>
      )}
      <GoalFeed session={session} />
      <Queue session={session} />
      {session.youAreHost && match && (
        <details>
          <summary>Convidar jogadores</summary>
          <Invite publicUrl={publicUrl} code={session.code} />
        </details>
      )}
      {playing && selectedPlayer && (
        <PlayerSheet
          code={code}
          player={selectedPlayer}
          team={selectedTeam}
          match={playing}
          api={api}
          onChanged={replace}
          onClose={() => setSelected(undefined)}
        />
      )}
    </main>
  )
}

function JoinForm({ code, api, onJoined }: { code: string; api: SessionApi; onJoined: (session: Session) => void }) {
  const [nickname, setNickname] = useState('')
  const [joining, setJoining] = useState(false)
  const [error, setError] = useState('')

  async function join(event: FormEvent) {
    event.preventDefault()
    if (!nickname.trim()) {
      setError('Informe seu apelido')
      return
    }
    setJoining(true)
    setError('')
    try {
      onJoined(await api.join(code, nickname.trim()))
    } catch (failure) {
      setError((failure as Error).message)
      setJoining(false)
    }
  }

  return (
    <form className="card highlight" onSubmit={join}>
      <h2>Entrar na partida {code}</h2>
      <label>
        Seu apelido
        <input value={nickname} maxLength={NICKNAME_MAX_LENGTH} onChange={(event) => setNickname(event.target.value)} />
      </label>
      {error && <p role="alert">{error}</p>}
      <button disabled={joining}>{joining ? 'Sorteando…' : 'Sortear meu time'}</button>
    </form>
  )
}

function YourSpot({ spot }: { spot: Spot }) {
  return (
    <p className={`your-spot ${spot.kind === 'team' ? spot.team : 'waiting'}`} role="status">
      {spot.kind === 'team'
        ? `Você é do time ${TEAM_NAMES[spot.team]}`
        : `Você é o ${spot.position}º da reserva`}
    </p>
  )
}

function Queue({ session }: { session: Session }) {
  if (session.queue.length === 0) {
    return null
  }
  return (
    <section className="card" aria-label="Reserva">
      <h2>Reserva</h2>
      <ol className="queue">
        {session.queue.map((participant) => (
          <li key={participant.number}>
            {participant.nickname}
            {participant.you && ' (você)'}
          </li>
        ))}
      </ol>
    </section>
  )
}
