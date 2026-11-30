import { TEAM_NAMES, type Match, type Team } from '../../domain/session'
import { MatchClock } from './MatchClock'

export function Scoreboard({ match }: { match: Match }) {
  return (
    <section className="scoreboard" aria-label="Placar">
      <TeamScore team="red" score={match.redScore} />
      <MatchClock match={match} />
      <TeamScore team="blue" score={match.blueScore} />
    </section>
  )
}

function TeamScore({ team, score }: { team: Team; score: number }) {
  return (
    <div className={`team-score ${team}`} aria-label={`${TEAM_NAMES[team]}: ${score}`}>
      <span>{TEAM_NAMES[team]}</span>
      {/* A chave faz o número animar quando muda. */}
      <strong key={score}>{score}</strong>
    </div>
  )
}
