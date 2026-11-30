import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../domain/ports'
import type { Session } from '../domain/session'
import { createPollingSessionFeed } from './pollingSessionFeed'

const session: Session = { code: 'FUT123', youAreHost: false, teamSize: 5, red: [], blue: [], queue: [] }

describe('createPollingSessionFeed', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('consulta imediatamente e repete no intervalo', async () => {
    const find = vi.fn().mockResolvedValue(session)
    const onSession = vi.fn()

    const stop = createPollingSessionFeed(find, 1000).watch('FUT123', onSession, vi.fn())
    await vi.advanceTimersByTimeAsync(2000)
    stop()

    expect(find).toHaveBeenCalledWith('FUT123')
    expect(onSession).toHaveBeenCalledTimes(3)
  })

  it('continua tentando depois de um erro', async () => {
    const error = new ApiError('unavailable', 'fora')
    const find = vi.fn().mockRejectedValueOnce(error).mockResolvedValue(session)
    const onSession = vi.fn()
    const onError = vi.fn()

    const stop = createPollingSessionFeed(find, 1000).watch('FUT123', onSession, onError)
    await vi.advanceTimersByTimeAsync(1000)
    stop()

    expect(onError).toHaveBeenCalledWith(error)
    expect(onSession).toHaveBeenCalledWith(session)
  })

  it('não inicia outra consulta enquanto a anterior não termina', async () => {
    const find = vi.fn(() => new Promise<Session>(() => {}))

    const stop = createPollingSessionFeed(find, 1000).watch('FUT123', vi.fn(), vi.fn())
    await vi.advanceTimersByTimeAsync(5000)
    stop()

    expect(find).toHaveBeenCalledTimes(1)
  })

  it('para de consultar e ignora respostas atrasadas depois de encerrado', async () => {
    let answer: (value: Session) => void = () => {}
    const find = vi.fn(() => new Promise<Session>((resolve) => (answer = resolve)))
    const onSession = vi.fn()

    const stop = createPollingSessionFeed(find, 1000).watch('FUT123', onSession, vi.fn())
    stop()
    answer(session)
    await vi.advanceTimersByTimeAsync(5000)

    expect(onSession).not.toHaveBeenCalled()
    expect(find).toHaveBeenCalledTimes(1)
  })
})
