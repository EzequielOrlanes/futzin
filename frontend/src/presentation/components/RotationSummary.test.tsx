import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { Match, Session } from '../../domain/session'
import { match } from '../testing'
import { RotationSummary } from './RotationSummary'

const player = (number: number, nickname: string) => ({ number, nickname, you: false, host: false })
const session: Session = {
  code: 'FUT123',
  youAreHost: false,
  teamSize: 1,
  red: [player(1, 'Ana')],
  blue: [player(3, 'Caio')],
  queue: [player(2, 'Bia')],
}

function show(overrides: Partial<Match>) {
  render(<RotationSummary session={session} match={match({ finished: true, ...overrides })} />)
  return screen.getByRole('region', { name: 'Fim de partida' })
}

describe('RotationSummary', () => {
  it('mostra o vencedor e quem trocou', () => {
    const summary = show({ redScore: 2, rotation: { loser: 'blue', drawn: false, entered: [3], left: [2] } })

    expect(summary).toHaveTextContent('Vitória do Vermelho!')
    expect(summary).toHaveTextContent('Entraram Caio')
    expect(summary).toHaveTextContent('Foram para a reserva Bia')
    expect(summary).not.toHaveTextContent('sorteio')
  })

  it('explica o sorteio no empate', () => {
    const summary = show({ rotation: { loser: 'blue', drawn: true, entered: [3], left: [2] } })

    expect(summary).toHaveTextContent('Empate!')
    expect(summary).toHaveTextContent('O sorteio definiu o Azul como time que sai primeiro.')
  })

  it('informa quando não há troca', () => {
    expect(show({ blueScore: 1 })).toHaveTextContent('Vitória do Azul!Sem reservas')
  })
})
