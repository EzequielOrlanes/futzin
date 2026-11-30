import { findParticipant, TEAM_NAMES, type Match, type Session, type Team } from '../../domain/session'

/** O resultado da partida encerrada e quem trocou com a reserva. */
export function RotationSummary({ session, match }: { session: Session; match: Match }) {
  const winner: Team | undefined =
    match.redScore === match.blueScore ? undefined : match.redScore > match.blueScore ? 'red' : 'blue'
  const { rotation } = match
  const names = (numbers: number[]) =>
    numbers.map((number) => findParticipant(session, number)?.nickname ?? '?').join(', ')

  return (
    <section className="card highlight" aria-label="Fim de partida">
      <h2>{winner ? `Vitória do ${TEAM_NAMES[winner]}!` : 'Empate!'}</h2>
      {rotation ? (
        <>
          {rotation.drawn && <p>O sorteio definiu o {TEAM_NAMES[rotation.loser]} como time que sai primeiro.</p>}
          <p className="swap in">
            <strong>Entraram</strong> {names(rotation.entered)}
          </p>
          <p className="swap out">
            <strong>Foram para a reserva</strong> {names(rotation.left)}
          </p>
        </>
      ) : (
        <p className="hint">Sem reservas: os times continuam iguais.</p>
      )}
    </section>
  )
}
