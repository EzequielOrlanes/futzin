import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../../domain/ports'
import type { Goal, Session } from '../../domain/session'
import { fakeApi, match } from '../testing'
import { PlayerSheet } from './PlayerSheet'

const player = { number: 1, nickname: 'Ana', you: true, host: false }
const session: Session = { code: 'FUT123', youAreHost: false, teamSize: 5, red: [player], blue: [], queue: [] }
const goal = (id: number, scorer: number, assistant: number | null = null): Goal => ({
  id,
  team: 'red',
  scorer,
  assistant,
})

function setup(goals: Goal[] = [], goalLimitReached = false) {
  const api = fakeApi()
  api.addGoal.mockResolvedValue(session)
  api.addAssist.mockResolvedValue(session)
  api.removeGoal.mockResolvedValue(session)
  api.removeAssist.mockResolvedValue(session)
  const onChanged = vi.fn()
  const onClose = vi.fn()
  render(
    <PlayerSheet
      code="FUT123"
      player={player}
      team="red"
      match={match({ goals, goalLimitReached })}
      api={api}
      onChanged={onChanged}
      onClose={onClose}
    />,
  )
  return { api, onChanged, onClose }
}

const click = (name: string) =>
  act(async () => {
    fireEvent.click(screen.getByRole('button', { name }))
  })

describe('PlayerSheet', () => {
  it('marca o gol, atualiza a sessão e fecha', async () => {
    const { api, onChanged, onClose } = setup()

    await click('Marcar gol')

    expect(api.addGoal).toHaveBeenCalledWith('FUT123', 1)
    expect(onChanged).toHaveBeenCalledWith(session)
    expect(onClose).toHaveBeenCalled()
  })

  it('só libera a assistência depois do gol de um colega', () => {
    setup([goal(1, 1)])

    expect(screen.getByRole('button', { name: 'Marcar assistência' })).toBeDisabled()
  })

  it('marca a assistência', async () => {
    const { api } = setup([goal(1, 3)])

    await click('Marcar assistência')

    expect(api.addAssist).toHaveBeenCalledWith('FUT123', 1)
  })

  it('desfaz o gol e a assistência mais recentes', async () => {
    const { api } = setup([goal(1, 1), goal(2, 1), goal(3, 3, 1)])

    await click('Desfazer gol')
    expect(api.removeGoal).toHaveBeenCalledWith('FUT123', 2)
  })

  it('desfaz a assistência', async () => {
    const { api } = setup([goal(3, 3, 1)])

    await click('Desfazer assistência')

    expect(api.removeAssist).toHaveBeenCalledWith('FUT123', 3)
  })

  it('não oferece desfazer quando não há lances', () => {
    setup()

    expect(screen.queryByRole('button', { name: /Desfazer/ })).not.toBeInTheDocument()
  })

  it('mostra o erro e continua aberto', async () => {
    const { api, onClose } = setup()
    api.addGoal.mockRejectedValue(new ApiError('invalid', 'Sem permissão'))

    await click('Marcar gol')

    expect(screen.getByRole('alert')).toHaveTextContent('Sem permissão')
    expect(onClose).not.toHaveBeenCalled()
  })

  it('bloqueia novos gols no limite, mas permite desfazer', () => {
    setup([goal(1, 1)], true)

    expect(screen.getByRole('button', { name: 'Marcar gol' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Desfazer gol' })).toBeEnabled()
  })

  it('fecha pelo botão', async () => {
    const { onClose } = setup()

    await click('Fechar')

    expect(onClose).toHaveBeenCalled()
  })
})
