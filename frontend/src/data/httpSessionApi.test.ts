import { afterEach, describe, expect, it, vi } from 'vitest'
import { createHttpSessionApi } from './httpSessionApi'

const session = { code: 'FUT123', youAreHost: false, red: [], blue: [], queue: [] }

function stubFetch(status: number, body: unknown = session) {
  const fetchMock = vi.fn(async (_url: string, _init?: RequestInit) => new Response(JSON.stringify(body), { status }))
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('createHttpSessionApi', () => {
  const api = createHttpSessionApi('http://api.test/', 'player-1')

  afterEach(() => vi.unstubAllGlobals())

  it('cria a sessão com o apelido do anfitrião', async () => {
    const fetchMock = stubFetch(201)

    await expect(api.create(5, 'Dono')).resolves.toEqual(session)

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('http://api.test/api/sessions')
    expect(init).toMatchObject({ method: 'POST', body: '{"teamSize":5,"hostNickname":"Dono"}' })
    expect(init?.headers).toMatchObject({ 'X-Player-Id': 'player-1', 'Content-Type': 'application/json' })
  })

  it('cria a sessão sem apelido quando o anfitrião só organiza', async () => {
    const fetchMock = stubFetch(201)

    await api.create(7)

    expect(fetchMock.mock.calls[0][1]?.body).toBe('{"teamSize":7}')
  })

  it('entra na sessão', async () => {
    const fetchMock = stubFetch(200)

    await api.join('FUT123', 'Zeca')

    expect(fetchMock.mock.calls[0][0]).toBe('http://api.test/api/sessions/FUT123/participants')
    expect(fetchMock.mock.calls[0][1]?.body).toBe('{"nickname":"Zeca"}')
  })

  it('inicia a partida', async () => {
    const fetchMock = stubFetch(200)

    await api.startMatch('FUT123', 5)

    expect(fetchMock.mock.calls[0][0]).toBe('http://api.test/api/sessions/FUT123/match')
    expect(fetchMock.mock.calls[0][1]?.body).toBe('{"durationMinutes":5}')
  })

  it('consulta a sessão', async () => {
    const fetchMock = stubFetch(200)

    await expect(api.find('FUT123')).resolves.toEqual(session)

    expect(fetchMock.mock.calls[0][0]).toBe('http://api.test/api/sessions/FUT123')
    expect(fetchMock.mock.calls[0][1]?.method).toBe('GET')
  })

  it.each([
    ['addGoal', 'POST', '/match/goals', '{"player":3}'],
    ['addAssist', 'POST', '/match/assists', '{"player":3}'],
    ['removeGoal', 'DELETE', '/match/goals/3', undefined],
    ['removeAssist', 'DELETE', '/match/goals/3/assist', undefined],
    ['changeTeamSize', 'POST', '/team-size', '{"teamSize":3}'],
  ] as const)('envia o lance %s', async (action, method, path, body) => {
    const fetchMock = stubFetch(200)

    await api[action]('FUT123', 3)

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('http://api.test/api/sessions/FUT123' + path)
    expect(init?.method).toBe(method)
    expect(init?.body).toBe(body)
  })

  it('encerra a partida', async () => {
    const fetchMock = stubFetch(200)

    await api.finishMatch('FUT123')

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('http://api.test/api/sessions/FUT123/match/finish')
    expect(init?.method).toBe('POST')
  })

  it('usa o mesmo endereço do front quando a URL da API é vazia', async () => {
    const fetchMock = stubFetch(200)

    await createHttpSessionApi('', 'player-1').find('FUT123')

    expect(fetchMock.mock.calls[0][0]).toBe('/api/sessions/FUT123')
  })

  it.each([
    [404, {}, 'not-found', 'Sessão não encontrada'],
    [400, { detail: 'O apelido é obrigatório' }, 'invalid', 'O apelido é obrigatório'],
    [403, { detail: 'Somente o anfitrião' }, 'invalid', 'Somente o anfitrião'],
    [409, { detail: 'Em andamento' }, 'invalid', 'Em andamento'],
    [500, {}, 'unavailable', 'Não foi possível falar com o servidor'],
  ])('traduz a resposta %i', async (status, body, kind, message) => {
    stubFetch(status, body)

    await expect(api.find('FUT123')).rejects.toMatchObject({ kind, message })
  })

  it('informa quando o servidor não responde', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('offline')))

    await expect(api.find('FUT123')).rejects.toMatchObject({ kind: 'unavailable' })
  })
})
