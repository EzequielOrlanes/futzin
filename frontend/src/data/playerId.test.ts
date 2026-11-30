import { beforeEach, describe, expect, it } from 'vitest'
import { loadPlayerId } from './playerId'

describe('loadPlayerId', () => {
  beforeEach(() => localStorage.clear())

  it('cria um identificador aleatório', () => {
    const first = loadPlayerId(localStorage)
    localStorage.clear()

    expect(first).toMatch(/^[0-9a-f]{32}$/)
    expect(loadPlayerId(localStorage)).not.toBe(first)
  })

  it('mantém o mesmo identificador no aparelho', () => {
    const first = loadPlayerId(localStorage)

    expect(loadPlayerId(localStorage)).toBe(first)
  })
})
