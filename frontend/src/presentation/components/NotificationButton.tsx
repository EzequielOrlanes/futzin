import { useEffect, useState } from 'react'
import type { Notifications } from '../../domain/ports'

export function NotificationButton({ code, notifications }: { code: string; notifications: Notifications }) {
  const [status] = useState(() => notifications.status())
  const [state, setState] = useState<'idle' | 'enabling' | 'enabled'>('idle')
  const [error, setError] = useState('')

  async function enable() {
    setState('enabling')
    setError('')
    try {
      await notifications.enable(code)
      setState('enabled')
    } catch (failure) {
      setError((failure as Error).message)
      setState('idle')
    }
  }

  // Quem já autorizou é inscrito de novo ao abrir a partida, sem precisar tocar em nada.
  useEffect(() => {
    if (status === 'granted') void enable()
  }, [status, code])

  if (status === 'unsupported') {
    return <p className="hint">Avisos indisponíveis neste endereço ou navegador.</p>
  }
  if (status === 'blocked') {
    return <p className="hint">Os avisos estão bloqueados nas configurações do navegador.</p>
  }
  if (state === 'enabled') {
    return <p className="notice">🔔 Avisos ativados</p>
  }
  return (
    <div className="notify">
      <button type="button" className="secondary" disabled={state === 'enabling'} onClick={enable}>
        <span aria-hidden="true">🔔 </span>Ativar avisos
      </button>
      {error && <p role="alert">{error}</p>}
    </div>
  )
}
