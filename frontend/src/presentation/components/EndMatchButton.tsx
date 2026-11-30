import { useState } from 'react'
import type { SessionApi } from '../../domain/ports'
import type { Session } from '../../domain/session'

interface Props {
  code: string
  api: SessionApi
  onEnded: (session: Session) => void
  /** Um time atingiu o limite de gols: a confirmação já aparece aberta. */
  goalLimitReached?: boolean
}

/** Encerrar troca os times, por isso pede uma confirmação. */
export function EndMatchButton({ code, api, onEnded, goalLimitReached }: Props) {
  const [confirming, setConfirming] = useState(false)
  const [ending, setEnding] = useState(false)
  const [error, setError] = useState('')

  async function end() {
    setEnding(true)
    setError('')
    try {
      onEnded(await api.finishMatch(code))
    } catch (failure) {
      setError((failure as Error).message)
      setEnding(false)
    }
  }

  if (!confirming && !goalLimitReached) {
    return (
      <button type="button" className="secondary" onClick={() => setConfirming(true)}>
        Encerrar partida
      </button>
    )
  }
  return (
    <div className="card">
      <p>
        {goalLimitReached
          ? 'Limite de gols atingido! Confirme o fim da partida ou desfaça o gol marcado por engano.'
          : 'Encerrar agora? Os reservas entram no lugar do time que perdeu.'}
      </p>
      {error && <p role="alert">{error}</p>}
      <div className="actions">
        <button type="button" disabled={ending} onClick={end}>
          Confirmar encerramento
        </button>
        {!goalLimitReached && (
          <button type="button" className="ghost" disabled={ending} onClick={() => setConfirming(false)}>
            Continuar jogando
          </button>
        )}
      </div>
    </div>
  )
}
