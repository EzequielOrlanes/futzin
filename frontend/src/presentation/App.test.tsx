import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, type SessionFeed } from '../domain/ports'
import type { Session } from '../domain/session'
import { App } from './App'
import { fakeApi, match } from './testing'

const empty: Session = { code: 'FUT123', youAreHost: false, teamSize: 5, red: [], blue: [], queue: [] }
const me = { number: 1, nickname: 'Zeca', you: true, host: false }
const other = { number: 2, nickname: 'Bia', you: false, host: false }

function setup(path: string) {
  window.history.pushState(null, '', path)
  let push: (session: Session) => void = () => {}
  let fail: (error: ApiError) => void = () => {}
  const stop = vi.fn()
  const feed: SessionFeed = {
    watch: vi.fn((_code, onSession, onError) => {
      push = (session) => act(() => onSession(session))
      fail = (error) => act(() => onError(error))
      return stop
    }),
  }
  const api = fakeApi()
  const notifications = { status: vi.fn(() => 'ask' as const), enable: vi.fn(async () => {}) }
  render(<App api={api} feed={feed} notifications={notifications} publicUrl="http://192.168.0.10:5173" />)
  return { api, feed, stop, notifications, push: (s: Session) => push(s), fail: (e: ApiError) => fail(e) }
}

const type = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
const click = async (name: string) =>
  act(async () => {
    fireEvent.click(screen.getByRole('button', { name }))
  })

describe('início', () => {
  beforeEach(() => window.history.pushState(null, '', '/'))

  it('cria a partida com o anfitrião jogando e abre o convite', async () => {
    const { api, feed } = setup('/')
    api.create.mockResolvedValue({ ...empty, youAreHost: true })

    type('Seu apelido', ' Dono ')
    await click('Criar partida')

    expect(api.create).toHaveBeenCalledWith(5, 'Dono')
    expect(window.location.pathname).toBe('/j/FUT123')
    expect(feed.watch).toHaveBeenCalledWith('FUT123', expect.any(Function), expect.any(Function))
  })

  it('cria a partida com o anfitrião só organizando', async () => {
    const { api } = setup('/')
    api.create.mockResolvedValue({ ...empty, youAreHost: true })

    fireEvent.click(screen.getByLabelText('Vou jogar'))
    await click('Criar partida')

    expect(api.create).toHaveBeenCalledWith(5, undefined)
  })

  it('cria a partida com o tamanho de time escolhido', async () => {
    const { api } = setup('/')
    api.create.mockResolvedValue({ ...empty, youAreHost: true })

    type('Jogadores por time', '7')
    type('Seu apelido', 'Dono')
    await click('Criar partida')

    expect(api.create).toHaveBeenCalledWith(7, 'Dono')
  })

  it('exige o apelido de quem vai jogar', async () => {
    const { api } = setup('/')

    await click('Criar partida')

    expect(screen.getByRole('alert')).toHaveTextContent('Informe seu apelido')
    expect(api.create).not.toHaveBeenCalled()
  })

  it('mostra a falha ao criar e permite tentar de novo', async () => {
    const { api } = setup('/')
    api.create.mockRejectedValue(new ApiError('unavailable', 'Servidor fora'))

    type('Seu apelido', 'Dono')
    await click('Criar partida')

    expect(screen.getByRole('alert')).toHaveTextContent('Servidor fora')
    expect(screen.getByRole('button', { name: 'Criar partida' })).toBeEnabled()
  })

  it('entra com um código digitado', async () => {
    setup('/')

    type('Código', 'fut123')
    await click('Entrar')

    expect(window.location.pathname).toBe('/j/FUT123')
  })

  it('recusa um código incompleto', async () => {
    setup('/')

    type('Código', 'abc')
    await click('Entrar')

    expect(screen.getByRole('alert')).toHaveTextContent('O código tem 6 letras ou números')
    expect(window.location.pathname).toBe('/')
  })
})

describe('sessão', () => {
  it('pede o apelido a quem ainda não entrou e revela o time', async () => {
    const { api, push, feed } = setup('/j/FUT123')
    expect(screen.getByRole('status')).toHaveTextContent('Carregando')
    push(empty)
    api.join.mockResolvedValue({ ...empty, blue: [me] })

    type('Seu apelido', 'Zeca')
    await click('Sortear meu time')

    expect(api.join).toHaveBeenCalledWith('FUT123', 'Zeca')
    expect(screen.getByRole('status')).toHaveTextContent('Você é do time Azul')
    expect(screen.queryByRole('button', { name: 'Sortear meu time' })).not.toBeInTheDocument()
    // Reinicia o acompanhamento para ignorar respostas anteriores à entrada.
    expect(feed.watch).toHaveBeenCalledTimes(2)
  })

  it('mostra o erro devolvido ao entrar', async () => {
    const { api, push } = setup('/j/FUT123')
    push(empty)
    api.join.mockRejectedValue(new ApiError('invalid', 'Apelido inválido'))

    type('Seu apelido', 'Zeca')
    await click('Sortear meu time')

    expect(screen.getByRole('alert')).toHaveTextContent('Apelido inválido')
  })

  it('atualiza o campo quando outras pessoas entram', () => {
    const { push } = setup('/j/FUT123')
    push({ ...empty, red: [me] })

    push({ ...empty, red: [me], blue: [other] })

    const blue = screen.getByRole('region', { name: 'Time Azul' })
    expect(within(blue).getByText('Bia')).toBeInTheDocument()
    expect(within(blue).getByRole('heading')).toHaveTextContent('Azul 1/5')
    expect(within(blue).getAllByText('Vaga')).toHaveLength(4)
    expect(screen.getByText('Zeca (você)')).toBeInTheDocument()
  })

  it('mostra a posição de quem está na fila', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, queue: [other, me] })

    expect(screen.getByRole('status')).toHaveTextContent('Você é o 2º da reserva')
    expect(within(screen.getByRole('region', { name: 'Reserva' })).getAllByRole('listitem')).toHaveLength(2)
  })

  it('mostra o QR só para o anfitrião, sem obrigá-lo a jogar', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, youAreHost: true })

    expect(screen.getByTitle('QR code do convite')).toBeInTheDocument()
    expect(screen.getByText('http://192.168.0.10:5173/j/FUT123')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Sortear meu time' })).not.toBeInTheDocument()
  })

  it('não mostra o QR aos jogadores', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, red: [me] })

    expect(screen.queryByTitle('QR code do convite')).not.toBeInTheDocument()
  })

  it('mantém o campo na tela quando a conexão cai', () => {
    const { push, fail } = setup('/j/FUT123')
    push({ ...empty, red: [me] })

    fail(new ApiError('unavailable', 'fora'))

    expect(screen.getByText('Sem conexão. Tentando de novo…')).toBeInTheDocument()
    expect(screen.getByText('Zeca (você)')).toBeInTheDocument()
  })

  it('mostra o placar e deixa o jogador marcar o próprio gol', async () => {
    const { api, push } = setup('/j/FUT123')
    const playing = { ...empty, red: [me], blue: [other], match: match() }
    push(playing)
    api.addGoal.mockResolvedValue({
      ...playing,
      match: match({ redScore: 1, goals: [{ id: 1, team: 'red', scorer: 1, assistant: null }] }),
    })

    expect(screen.queryByRole('button', { name: /Bia/ })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Zeca/ }))
    await click('Marcar gol')

    expect(api.addGoal).toHaveBeenCalledWith('FUT123', 1)
    expect(screen.getByLabelText('Vermelho: 1')).toBeInTheDocument()
    expect(within(screen.getByRole('region', { name: 'Lances' })).getByText('Zeca')).toBeInTheDocument()
  })

  it('deixa o anfitrião marcar para qualquer jogador', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, youAreHost: true, red: [other], match: match() })
    fireEvent.click(screen.getByRole('button', { name: /Bia/ }))

    expect(screen.getByRole('dialog', { name: 'Lances de Bia' })).toBeInTheDocument()
  })

  it('não permite marcar antes de a partida começar', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, red: [me] })

    expect(screen.queryByRole('button', { name: /Zeca/ })).not.toBeInTheDocument()
  })

  it('oferece os avisos a quem está na partida', async () => {
    const { push, notifications } = setup('/j/FUT123')
    push({ ...empty, red: [me] })

    await click('Ativar avisos')

    expect(notifications.enable).toHaveBeenCalledWith('FUT123')
  })

  it('desenha tantas vagas quanto o tamanho do time', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, teamSize: 7, red: [me] })

    const red = screen.getByRole('region', { name: 'Time Vermelho' })
    expect(within(red).getByRole('heading')).toHaveTextContent('Vermelho 1/7')
    expect(within(red).getAllByRole('listitem')).toHaveLength(7)
  })

  it('mostra a troca ao fim da partida e trava os lances', () => {
    const { push } = setup('/j/FUT123')
    const rotation = { loser: 'blue' as const, drawn: false, entered: [1], left: [2] }

    push({ ...empty, youAreHost: true, red: [me], queue: [other], match: match({ finished: true, rotation }) })

    expect(screen.getByRole('region', { name: 'Fim de partida' })).toHaveTextContent('Zeca')
    expect(screen.queryByRole('button', { name: /Zeca/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Encerrar partida' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Iniciar partida' })).toBeInTheDocument()
  })

  it('mostra o botão de encerrar somente ao anfitrião', () => {
    const { push } = setup('/j/FUT123')

    push({ ...empty, red: [me], match: match() })
    expect(screen.queryByRole('button', { name: 'Encerrar partida' })).not.toBeInTheDocument()

    push({ ...empty, youAreHost: true, red: [me], match: match() })
    expect(screen.getByRole('button', { name: 'Encerrar partida' })).toBeInTheDocument()
  })

  it('avisa quando a sessão não existe e volta ao início', async () => {
    const { fail, stop } = setup('/j/FUT123')
    fail(new ApiError('not-found', 'Sessão não encontrada'))

    await click('Voltar ao início')

    expect(window.location.pathname).toBe('/')
    expect(stop).toHaveBeenCalled()
  })
})
