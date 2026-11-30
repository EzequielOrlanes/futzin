import { useEffect, useState } from 'react'
import { formatClock, type Match } from '../../domain/session'

const TICK_MS = 250

export function MatchClock({ match }: { match: Match }) {
  const remaining = useCountdown(match)
  return (
    <div className={remaining > 0 ? 'clock' : 'clock over'}>
      <p role="timer">{formatClock(remaining)}</p>
      <p>{match.finished ? 'Encerrada' : remaining > 0 ? 'Em jogo' : 'Tempo esgotado'}</p>
    </div>
  )
}

/**
 * Conta o tempo localmente a partir do restante enviado pelo servidor. Entre as respostas da mesma
 * partida vale o fim mais cedo, que é o que sofreu menos atraso de rede.
 */
function useCountdown({ startedAt, remainingMillis }: Match) {
  const [end, setEnd] = useState(() => ({ startedAt, at: Date.now() + remainingMillis }))
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    const at = Date.now() + remainingMillis
    setEnd((current) => ({
      startedAt,
      at: current.startedAt === startedAt ? Math.min(current.at, at) : at,
    }))
    setNow(Date.now())
  }, [startedAt, remainingMillis])

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), TICK_MS)
    return () => clearInterval(timer)
  }, [])

  return Math.max(0, Math.min(end.at - now, remainingMillis))
}
