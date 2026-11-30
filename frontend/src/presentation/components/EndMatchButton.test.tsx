import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../../domain/ports'
import type { Session } from '../../domain/session'
import { fakeApi } from '../testing'
import { EndMatchButton } from './EndMatchButton'

const session: Session = { code: 'FUT123', youAreHost: true, teamSize: 5, red: [], blue: [], queue: [] }

function setup(goalLimitReached = false) {
  const api = fakeApi()
  const onEnded = vi.fn()
  render(<EndMatchButton code="FUT123" api={api} onEnded={onEnded} goalLimitReached={goalLimitReached} />)
  return { api, onEnded }
}

const click = (name: string) =>
  act(async () => {
    fireEvent.click(screen.getByRole('button', { name }))
  })

describe('EndMatchButton', () => {
  it('encerra somente depois da confirmação', async () => {
    const { api, onEnded } = setup()
    api.finishMatch.mockResolvedValue(session)

    await click('Encerrar partida')
    expect(api.finishMatch).not.toHaveBeenCalled()
    await click('Confirmar encerramento')

    expect(api.finishMatch).toHaveBeenCalledWith('FUT123')
    expect(onEnded).toHaveBeenCalledWith(session)
  })

  it('pede a confirmação assim que o limite de gols é atingido', async () => {
    const { api } = setup(true)
    api.finishMatch.mockResolvedValue(session)

    expect(screen.getByText(/Limite de gols atingido/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Continuar jogando' })).not.toBeInTheDocument()
    expect(api.finishMatch).not.toHaveBeenCalled()
    await click('Confirmar encerramento')

    expect(api.finishMatch).toHaveBeenCalledWith('FUT123')
  })

  it('permite desistir', async () => {
    const { api } = setup()

    await click('Encerrar partida')
    await click('Continuar jogando')

    expect(screen.getByRole('button', { name: 'Encerrar partida' })).toBeInTheDocument()
    expect(api.finishMatch).not.toHaveBeenCalled()
  })

  it('mostra a recusa do servidor', async () => {
    const { api } = setup()
    api.finishMatch.mockRejectedValue(new ApiError('invalid', 'A partida já foi encerrada'))

    await click('Encerrar partida')
    await click('Confirmar encerramento')

    expect(screen.getByRole('alert')).toHaveTextContent('A partida já foi encerrada')
    expect(screen.getByRole('button', { name: 'Confirmar encerramento' })).toBeEnabled()
  })
})
