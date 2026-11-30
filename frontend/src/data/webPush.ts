import { ApiError, type Notifications, type NotificationStatus } from '../domain/ports'

const WORKER_TIMEOUT_MS = 10_000

/** Notificações pelo padrão Web Push do navegador. */
export function createWebPush(baseUrl: string, playerId: string): Notifications {
  const root = baseUrl.replace(/\/+$/, '')

  function status(): NotificationStatus {
    // Em HTTP fora do localhost o navegador não oferece service worker.
    if (!('serviceWorker' in navigator) || !('PushManager' in window) || !('Notification' in window)) {
      return 'unsupported'
    }
    if (Notification.permission === 'denied') return 'blocked'
    return Notification.permission === 'granted' ? 'granted' : 'ask'
  }

  async function publicKey(): Promise<string> {
    const response = await fetch(`${root}/api/push/public-key`)
    if (response.status === 404) throw new ApiError('invalid', 'Os avisos não estão configurados no servidor')
    if (!response.ok) throw new ApiError('unavailable', 'Não foi possível falar com o servidor')
    return ((await response.json()) as { publicKey: string }).publicKey
  }

  async function subscribe(key: string): Promise<PushSubscription> {
    const registration = await ready()
    const applicationServerKey = decodeBase64Url(key)
    const current = await registration.pushManager.getSubscription()
    if (current) {
      if (sameKey(current.options.applicationServerKey, applicationServerKey)) return current
      // A chave do servidor mudou: a inscrição antiga não serve mais.
      await current.unsubscribe()
    }
    return registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey })
  }

  return {
    status,
    async enable(code) {
      if (status() === 'unsupported') throw new ApiError('invalid', 'Este navegador não permite avisos')
      if ((await Notification.requestPermission()) !== 'granted') {
        throw new ApiError('invalid', 'A permissão de avisos não foi concedida')
      }
      const subscription = await subscribe(await publicKey())
      const response = await fetch(`${root}/api/sessions/${encodeURIComponent(code)}/subscriptions`, {
        method: 'POST',
        headers: { 'X-Player-Id': playerId, 'Content-Type': 'application/json' },
        body: JSON.stringify(subscription),
      })
      if (!response.ok) throw new ApiError('unavailable', 'Não foi possível ativar os avisos')
    },
  }
}

/** `serviceWorker.ready` nunca falha; sem um limite, a tela ficaria esperando para sempre. */
function ready(): Promise<ServiceWorkerRegistration> {
  return new Promise((resolve, reject) => {
    const timer = setTimeout(
      () => reject(new ApiError('unavailable', 'O app ainda não está pronto. Recarregue a página')),
      WORKER_TIMEOUT_MS,
    )
    void navigator.serviceWorker.ready.then((registration) => {
      clearTimeout(timer)
      resolve(registration)
    })
  })
}

function decodeBase64Url(value: string): Uint8Array<ArrayBuffer> {
  const binary = atob(value.replace(/-/g, '+').replace(/_/g, '/'))
  return Uint8Array.from(binary, (char) => char.charCodeAt(0))
}

function sameKey(current: ArrayBuffer | null, expected: Uint8Array): boolean {
  if (!current) return false
  const bytes = new Uint8Array(current)
  return bytes.length === expected.length && bytes.every((byte, index) => byte === expected[index])
}
