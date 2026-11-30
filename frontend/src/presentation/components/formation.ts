/** Jogadores por linha, do gol ao meio-campo, para cada tamanho de time. */
const ROWS: Record<number, number[]> = {
  1: [1],
  2: [1, 1],
  3: [1, 2],
  4: [1, 2, 1],
  5: [1, 1, 2, 1],
  6: [1, 2, 2, 1],
  7: [1, 2, 3, 1],
  8: [1, 3, 3, 1],
  9: [1, 3, 3, 2],
  10: [1, 4, 3, 2],
  11: [1, 4, 4, 2],
}

const FIRST_ROW = 14
const LAST_ROW = 82

export interface Spot {
  /** Em % da largura do campo. */
  x: number
  /** Em % da metade do time: do gol (0) até o meio (100). */
  y: number
  /** Largura disponível para o jogador, em % do campo. */
  width: number
}

/** Lugares no campo para um time. Ainda não são posições escolhidas pelos jogadores. */
export function formation(teamSize: number): Spot[] {
  const rows = ROWS[teamSize] ?? ROWS[5]
  const step = rows.length > 1 ? (LAST_ROW - FIRST_ROW) / (rows.length - 1) : 0
  return rows.flatMap((count, row) =>
    Array.from({ length: count }, (_, index) => ({
      x: ((index + 0.5) * 100) / count,
      y: rows.length > 1 ? FIRST_ROW + row * step : 45,
      width: Math.min(30, 96 / count),
    })),
  )
}
