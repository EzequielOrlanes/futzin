import { statsOf, TEAM_NAMES, type Match, type Participant, type Team } from '../../domain/session'
import { formation } from './formation'

interface Props {
  red: Participant[]
  blue: Participant[]
  teamSize: number
  match?: Match | null
  /** Quando presente, indica quem pode ser tocado para registrar lances. */
  canSelect?: (player: Participant) => boolean
  onSelect?: (player: Participant) => void
}

export function Field({ red, blue, ...rest }: Props) {
  return (
    <div className={rest.teamSize > 7 ? 'field crowded' : 'field'}>
      <svg viewBox="0 0 100 150" preserveAspectRatio="none" aria-hidden="true">
        <rect x="3" y="3" width="94" height="144" rx="2" />
        <line x1="3" y1="75" x2="97" y2="75" />
        <circle cx="50" cy="75" r="14" />
        <rect x="26" y="3" width="48" height="20" />
        <rect x="26" y="127" width="48" height="20" />
        <rect x="40" y="0.8" width="20" height="2.2" />
        <rect x="40" y="147" width="20" height="2.2" />
      </svg>
      <TeamHalf team="red" players={red} {...rest} />
      <TeamHalf team="blue" players={blue} {...rest} />
    </div>
  )
}

function TeamHalf({ team, players, teamSize, match, canSelect, onSelect }: Omit<Props, 'red' | 'blue'> & {
  team: Team
  players: Participant[]
}) {
  return (
    <section className={`half ${team}`} aria-label={`Time ${TEAM_NAMES[team]}`}>
      <h2>
        {TEAM_NAMES[team]} {players.length}/{teamSize}
      </h2>
      <ul>
        {formation(teamSize).map((spot, index) => {
          const player = players[index]
          const y = team === 'red' ? spot.y : 100 - spot.y
          const style = { left: `${spot.x}%`, top: `${y}%`, width: `${spot.width}%` }
          if (!player) {
            return (
              <li key={index} className="player empty" style={style}>
                <span className="shirt" aria-hidden="true">
                  +
                </span>
                <span className="name">Vaga</span>
              </li>
            )
          }
          const { goals, assists } = statsOf(match, player.number)
          const content = (
            <>
              <span className="shirt" aria-hidden="true">
                {Array.from(player.nickname)[0].toUpperCase()}
              </span>
              {goals > 0 && (
                <span className="badge goals" aria-label={`Gols: ${goals}`}>
                  ⚽{goals}
                </span>
              )}
              {assists > 0 && (
                <span className="badge assists" aria-label={`Assistências: ${assists}`}>
                  👟{assists}
                </span>
              )}
              <span className="name">{player.nickname + (player.you ? ' (você)' : '')}</span>
            </>
          )
          return (
            <li key={player.number} className={player.you ? 'player you' : 'player'} style={style}>
              {canSelect?.(player) ? (
                <button type="button" onClick={() => onSelect?.(player)}>
                  {content}
                </button>
              ) : (
                content
              )}
            </li>
          )
        })}
      </ul>
    </section>
  )
}
