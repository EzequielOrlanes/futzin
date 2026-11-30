import { afterEach, describe, expect, it, vi } from 'vitest'
import { createWebPush } from './webPush'

// "AQID" em base64url são os bytes 1, 2, 3.
const KEY = 'AQID'
const subscription = (bytes = [1, 2, 3]) => ({
  options: { applicationServerKey: new Uint8Array(bytes).buffer },
  unsubscribe: vi.fn(async () => true),
  toJSON: () => ({ endpoint: 'https://push/1', keys: { p256dh: 'k', auth: 'a' } }),
})

function browser({ permission = 'default', answer = 'granted', current = null as object | null } = {}) {
  const pushManager = {
    getSubscription: vi.fn(async () => current),
    subscribe: vi.fn(async () => subscription()),
  }
  vi.stubGlobal('Notification', { permission, requestPermission: vi.fn(async () => answer) })
  vi.stubGlobal('PushManager', class {})
  vi.stubGlobal('navigator', { serviceWorker: { ready: Promise.resolve({ pushManager }) } })
  return pushManager
}

function server(keyStatus = 200, saveStatus = 204) {
  const fetchMock = vi.fn(async (url: string, _init?: RequestInit) =>
    url.endsWith('/public-key')
      ? new Response(JSON.stringify({ publicKey: KEY }), { status: keyStatus })
      : new Response(null, { status: saveStatus }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('createWebPush', () => {
  const push = createWebPush('', 'player-1')

  afterEach(() => vi.unstubAllGlobals())

  it('informa quando o navegador não suporta avisos', async () => {
    vi.stubGlobal('navigator', {})

    expect(push.status()).toBe('unsupported')
    await expect(push.enable('FUT123')).rejects.toThrow('não permite avisos')
  })

  it.each([
    ['default', 'ask'],
    ['granted', 'granted'],
    ['denied', 'blocked'],
  ])('traduz a permissão %s', (permission, status) => {
    browser({ permission })

    expect(push.status()).toBe(status)
  })

  it('inscreve o aparelho na sessão', async () => {
    const pushManager = browser()
    const fetchMock = server()

    await push.enable('FUT123')

    expect(pushManager.subscribe).toHaveBeenCalledWith({
      userVisibleOnly: true,
      applicationServerKey: new Uint8Array([1, 2, 3]),
    })
    const [url, init] = fetchMock.mock.calls[1]
    expect(url).toBe('/api/sessions/FUT123/subscriptions')
    expect(init?.headers).toMatchObject({ 'X-Player-Id': 'player-1' })
    expect(JSON.parse(init?.body as string)).toEqual(subscription().toJSON())
  })

  it('reaproveita a inscrição feita com a mesma chave', async () => {
    const pushManager = browser({ current: subscription() })
    server()

    await push.enable('FUT123')

    expect(pushManager.subscribe).not.toHaveBeenCalled()
  })

  it('refaz a inscrição quando a chave do servidor muda', async () => {
    const old = subscription([9, 9, 9])
    const pushManager = browser({ current: old })
    server()

    await push.enable('FUT123')

    expect(old.unsubscribe).toHaveBeenCalled()
    expect(pushManager.subscribe).toHaveBeenCalled()
  })

  it('para quando a permissão é recusada', async () => {
    browser({ answer: 'denied' })
    const fetchMock = server()

    await expect(push.enable('FUT123')).rejects.toThrow('permissão')
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it.each([
    [404, 204, 'não estão configurados'],
    [500, 204, 'falar com o servidor'],
    [200, 403, 'ativar os avisos'],
  ])('mostra a falha do servidor (%i, %i)', async (keyStatus, saveStatus, message) => {
    browser()
    server(keyStatus, saveStatus)

    await expect(push.enable('FUT123')).rejects.toThrow(message)
  })
})
