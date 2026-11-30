import { act, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { match as buildMatch } from '../testing'
import { MatchClock } from './MatchClock'

const match = buildMatch({ remainingMillis: 600_000 })
const advance = (millis: number) => act(() => vi.advanceTimersByTime(millis))
const time = () => screen.getByRole('timer').textContent

describe('MatchClock', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('faz a contagem regressiva', () => {
    render(<MatchClock match={match} />)
    expect(time()).toBe('10:00')

    advance(61_000)

    expect(time()).toBe('08:59')
    expect(screen.getByText('Em jogo')).toBeInTheDocument()
  })

  it('avisa quando o tempo acaba', () => {
    render(<MatchClock match={{ ...match, remainingMillis: 2_000 }} />)

    advance(5_000)

    expect(time()).toBe('00:00')
    expect(screen.getByText('Tempo esgotado')).toBeInTheDocument()
  })

  it('mostra quando a partida foi encerrada', () => {
    render(<MatchClock match={{ ...match, finished: true, remainingMillis: 0 }} />)

    expect(time()).toBe('00:00')
    expect(screen.getByText('Encerrada')).toBeInTheDocument()
  })

  it('não volta o relógio quando uma resposta chega atrasada', () => {
    const view = render(<MatchClock match={match} />)
    advance(10_000)

    // O servidor calculou 591 s, mas a resposta levou 1 s para chegar.
    view.rerender(<MatchClock match={{ ...match, remainingMillis: 591_000 }} />)

    expect(time()).toBe('09:50')
  })

  it('recomeça em uma nova partida', () => {
    const view = render(<MatchClock match={{ ...match, remainingMillis: 0 }} />)

    view.rerender(<MatchClock match={buildMatch({ startedAt: 'b', remainingMillis: 300_000 })} />)

    expect(time()).toBe('05:00')
  })
})
