import { describe, expect, it } from 'vitest'
import { formation } from './formation'

describe('formation', () => {
  it.each(Array.from({ length: 11 }, (_, index) => index + 1))('tem um lugar para cada um dos %i jogadores', (size) => {
    const spots = formation(size)

    expect(spots).toHaveLength(size)
    expect(new Set(spots.map((spot) => `${spot.x},${spot.y}`)).size).toBe(size)
    for (const spot of spots) {
      expect(spot.x - spot.width / 2).toBeGreaterThanOrEqual(0)
      expect(spot.x + spot.width / 2).toBeLessThanOrEqual(100)
      expect(spot.y).toBeGreaterThan(0)
      expect(spot.y).toBeLessThan(100)
    }
  })
})
