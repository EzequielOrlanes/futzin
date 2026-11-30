import { describe, expect, it, vi } from 'vitest'
import source from '../../public/push-sw.js?raw'

type Handler = (event: object) => void

function load(openWindows: { url: string; focus: () => void }[] = []) {
  const handlers: Record<string, Handler> = {}
  const self = {
    addEventListener: (type: string, handler: Handler) => (handlers[type] = handler),
    registration: { showNotification: vi.fn(async () => {}) },
    clients: { matchAll: vi.fn(async () => openWindows), openWindow: vi.fn(async () => {}) },
    location: { origin: 'http://app.test' },
  }
  new Function('self', source)(self)

  async function dispatch(type: string, event: object) {
    let pending: Promise<unknown> = Promise.resolve()
    handlers[type]({ ...event, waitUntil: (promise: Promise<unknown>) => (pending = promise) })
    await pending
  }
  return { self, dispatch }
}

const click = { notification: { close: vi.fn(), data: { path: '/j/FUT123' } } }

describe('service worker de notificações', () => {
  it('mostra o aviso recebido', async () => {
    const { self, dispatch } = load()

    await dispatch('push', { data: { json: () => ({ title: 'Começou', body: '10 minutos', path: '/j/FUT123' }) } })

    expect(self.registration.showNotification).toHaveBeenCalledWith(
      'Começou',
      expect.objectContaining({ body: '10 minutos', data: { path: '/j/FUT123' } }),
    )
  })

  it('abre a partida ao tocar no aviso', async () => {
    const { self, dispatch } = load()

    await dispatch('notificationclick', click)

    expect(click.notification.close).toHaveBeenCalled()
    expect(self.clients.openWindow).toHaveBeenCalledWith('http://app.test/j/FUT123')
  })

  it('volta para a aba já aberta', async () => {
    const open = { url: 'http://app.test/j/FUT123', focus: vi.fn() }
    const { self, dispatch } = load([open])

    await dispatch('notificationclick', click)

    expect(open.focus).toHaveBeenCalled()
    expect(self.clients.openWindow).not.toHaveBeenCalled()
  })
})
