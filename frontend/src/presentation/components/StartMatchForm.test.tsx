import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../../domain/ports'
import type { Session } from '../../domain/session'
import { fakeApi, match } from '../testing'
import { StartMatchForm } from './StartMatchForm'

const player = { number: 1, nickname: 'Ana', you: false, host: false }
const session: Session = { code: 'FUT123', youAreHost: true, teamSize: 5, red: [player], blue: [player], queue: [] }

function setup(current: Session = session) {
  const api = fakeApi()
  const onStarted = vi.fn()
  render(<StartMatchForm session={current} api={api} onStarted={onStarted} />)
  return { api, onStarted }
}

const submit = () =>
  act(async () => {
    fireEvent.click(screen.getByRole('button', { name: 'Iniciar partida' }))
  })

describe('StartMatchForm', () => {
  it('inicia com times incompletos, avisando quantos faltam', async () => {
    const { api, onStarted } = setup()
    api.startMatch.mockResolvedValue(session)
    expect(screen.getByText('Faltam 8 jogadores. Dá para iniciar mesmo assim.')).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText('Duração (minutos)'), { target: { value: '5' } })
    await submit()

    expect(api.startMatch).toHaveBeenCalledWith('FUT123', 5, undefined)
    expect(onStarted).toHaveBeenCalledWith(session)
  })

  it('envia o limite de gols escolhido', async () => {
    const { api } = setup()
    api.startMatch.mockResolvedValue(session)

    fireEvent.change(screen.getByLabelText('Limite de gols (opcional)'), { target: { value: '3' } })
    await submit()

    expect(api.startMatch).toHaveBeenCalledWith('FUT123', 10, 3)
  })

  it('repete a duração e o limite da última partida', () => {
    setup({ ...session, match: match({ finished: true, durationSeconds: 420, goalLimit: 2 }) })

    expect(screen.getByLabelText('Duração (minutos)')).toHaveValue(7)
    expect(screen.getByLabelText('Limite de gols (opcional)')).toHaveValue(2)
  })

  it('usa 10 minutos por padrão', () => {
    setup()

    expect(screen.getByLabelText('Duração (minutos)')).toHaveValue(10)
  })

  it('não avisa quando os times estão completos', () => {
    const full = Array.from({ length: 5 }, () => player)

    setup({ ...session, red: full, blue: full })

    expect(screen.queryByText(/iniciar mesmo assim/)).not.toBeInTheDocument()
  })

  it('bloqueia quando um time está vazio', () => {
    setup({ ...session, blue: [] })

    expect(screen.getByRole('button', { name: 'Iniciar partida' })).toBeDisabled()
    expect(screen.getByText('Cada time precisa de pelo menos 1 jogador.')).toBeInTheDocument()
  })

  it('mostra a recusa do servidor', async () => {
    const { api } = setup()
    api.startMatch.mockRejectedValue(new ApiError('invalid', 'Já existe uma partida em andamento'))

    await submit()

    expect(screen.getByRole('alert')).toHaveTextContent('Já existe uma partida em andamento')
  })

  it('some durante a partida', () => {
    setup({ ...session, match: match() })

    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })

  it('considera o tamanho escolhido para os times', () => {
    setup({ ...session, teamSize: 2 })

    expect(screen.getByText('Faltam 2 jogadores. Dá para iniciar mesmo assim.')).toBeInTheDocument()
  })

  it('muda quantos jogam de cada lado', async () => {
    const { api, onStarted } = setup()
    api.changeTeamSize.mockResolvedValue(session)

    await act(async () => {
      fireEvent.change(screen.getByLabelText('Jogadores por time'), { target: { value: '7' } })
    })

    expect(api.changeTeamSize).toHaveBeenCalledWith('FUT123', 7)
    expect(onStarted).toHaveBeenCalledWith(session)
  })

  it('volta quando a partida é encerrada', () => {
    setup({ ...session, match: match({ finished: true, remainingMillis: 0 }) })

    expect(screen.getByRole('button', { name: 'Iniciar partida' })).toBeInTheDocument()
  })
})
