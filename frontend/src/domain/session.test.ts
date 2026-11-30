import { describe, expect, it } from 'vitest'
import {
  canAssist,
  canEdit,
  codeFromPath,
  findParticipant,
  findYourSpot,
  formatClock,
  inviteUrl,
  isOnlyLocalUrl,
  parseCode,
  statsOf,
  type Match,
  type Session,
} from './session'

const other = { number: 1, nickname: 'Outro', you: false, host: false }
const me = { number: 2, nickname: 'Eu', you: true, host: false }
const empty: Session = { code: 'FUT123', youAreHost: false, teamSize: 5, red: [], blue: [], queue: [] }

describe('findYourSpot', () => {
  it('encontra o time do jogador', () => {
    expect(findYourSpot({ ...empty, red: [other], blue: [me] })).toEqual({ kind: 'team', team: 'blue' })
    expect(findYourSpot({ ...empty, red: [me] })).toEqual({ kind: 'team', team: 'red' })
  })

  it('informa a posição na fila começando em 1', () => {
    expect(findYourSpot({ ...empty, queue: [other, me] })).toEqual({ kind: 'queue', position: 2 })
  })

  it('não retorna nada para quem ainda não entrou', () => {
    expect(findYourSpot({ ...empty, red: [other] })).toBeUndefined()
  })
})

describe('parseCode', () => {
  it('aceita minúsculas e espaços nas pontas', () => {
    expect(parseCode(' fut123 ')).toBe('FUT123')
  })

  it.each(['', 'FUT12', 'FUT1234', 'FUT 12', 'FUT-12'])('recusa "%s"', (input) => {
    expect(parseCode(input)).toBeUndefined()
  })
})

describe('lances', () => {
  const match: Match = {
    startedAt: 'a',
    durationSeconds: 600,
    remainingMillis: 1,
    goalLimit: null,
    goalLimitReached: false,
    finished: false,
    rotation: null,
    redScore: 2,
    blueScore: 0,
    goals: [
      { id: 1, team: 'red', scorer: 1, assistant: 2 },
      { id: 2, team: 'red', scorer: 1, assistant: null },
    ],
  }

  it('conta gols e assistências do jogador', () => {
    expect(statsOf(match, 1)).toEqual({ goals: 2, assists: 0 })
    expect(statsOf(match, 2)).toEqual({ goals: 0, assists: 1 })
    expect(statsOf(null, 1)).toEqual({ goals: 0, assists: 0 })
  })

  it('só permite assistência quando um colega tem gol sem assistência', () => {
    expect(canAssist(match, 'red', 2)).toBe(true)
    expect(canAssist(match, 'red', 1)).toBe(false)
    expect(canAssist(match, 'blue', 3)).toBe(false)
  })

  it('permite alterar os próprios lances, ou todos para o anfitrião', () => {
    const session = { ...empty, red: [other], blue: [me] }

    expect(canEdit(session, 2)).toBe(true)
    expect(canEdit(session, 1)).toBe(false)
    expect(canEdit({ ...session, youAreHost: true }, 1)).toBe(true)
  })

  it('encontra o participante pelo número, inclusive na fila', () => {
    expect(findParticipant({ ...empty, queue: [me] }, 2)).toBe(me)
    expect(findParticipant(empty, 2)).toBeUndefined()
  })
})

describe('formatClock', () => {
  it.each([
    [600_000, '10:00'],
    [59_001, '01:00'],
    [9_000, '00:09'],
    [1, '00:01'],
    [0, '00:00'],
    [-500, '00:00'],
  ])('formata %i ms como %s', (millis, text) => {
    expect(formatClock(millis)).toBe(text)
  })
})

describe('links', () => {
  it('lê o código do caminho do convite', () => {
    expect(codeFromPath('/j/fut123')).toBe('FUT123')
    expect(codeFromPath('/j/FUT123/')).toBe('FUT123')
  })

  it.each(['/', '/j/', '/j/abc', '/outra/FUT123'])('ignora o caminho "%s"', (path) => {
    expect(codeFromPath(path)).toBeUndefined()
  })

  it('monta o link do convite sem barra duplicada', () => {
    expect(inviteUrl('http://192.168.0.10:5173/', 'FUT123')).toBe('http://192.168.0.10:5173/j/FUT123')
  })

  it('reconhece links que só funcionam no próprio aparelho', () => {
    expect(isOnlyLocalUrl('http://localhost:5173')).toBe(true)
    expect(isOnlyLocalUrl('http://127.0.0.1:5173')).toBe(true)
    expect(isOnlyLocalUrl('http://192.168.0.10:5173')).toBe(false)
  })
})
