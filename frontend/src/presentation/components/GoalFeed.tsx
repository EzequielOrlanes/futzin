import { findParticipant, TEAM_NAMES, type Session } from '../../domain/session'

/** Os gols da partida, do mais recente ao mais antigo. */
export function GoalFeed({ session }: { session: Session }) {
  const goals = session.match?.goals ?? []
  if (goals.length === 0) {
    return null
  }
  const name = (number: number) => findParticipant(session, number)?.nickname ?? '?'
  return (
    <section className="card" aria-label="Lances">
      <h2>Lances</h2>
      <ol className="feed">
        {goals.toReversed().map((goal) => (
          <li key={goal.id} className={goal.team}>
            <span aria-hidden="true">⚽</span>
            <div>
              <strong>{name(goal.scorer)}</strong>
              {goal.assistant !== null && <small>Assistência de {name(goal.assistant)}</small>}
            </div>
            <span className="tag">{TEAM_NAMES[goal.team]}</span>
          </li>
        ))}
      </ol>
    </section>
  )
}
