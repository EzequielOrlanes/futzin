import { vi } from 'vitest'
import type { SessionApi } from '../domain/ports'
import type { Match } from '../domain/session'

/** Apoio aos testes das telas. */
export function fakeApi() {
  return {
    create: vi.fn<SessionApi['create']>(),
    join: vi.fn<SessionApi['join']>(),
    startMatch: vi.fn<SessionApi['startMatch']>(),
    finishMatch: vi.fn<SessionApi['finishMatch']>(),
    changeTeamSize: vi.fn<SessionApi['changeTeamSize']>(),
    addGoal: vi.fn<SessionApi['addGoal']>(),
    addAssist: vi.fn<SessionApi['addAssist']>(),
    removeGoal: vi.fn<SessionApi['removeGoal']>(),
    removeAssist: vi.fn<SessionApi['removeAssist']>(),
  }
}

export function match(overrides: Partial<Match> = {}): Match {
  return {
    startedAt: 'a',
    durationSeconds: 600,
    remainingMillis: 600_000,
    goalLimit: null,
    goalLimitReached: false,
    redScore: 0,
    blueScore: 0,
    goals: [],
    finished: false,
    rotation: null,
    ...overrides,
  }
}
