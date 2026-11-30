import { ApiError, type SessionApi } from '../domain/ports'
import type { Session } from '../domain/session'

const READ_TIMEOUT_MS = 15_000

export interface HttpSessionApi extends SessionApi {
  find(code: string): Promise<Session>
}

export function createHttpSessionApi(baseUrl: string, playerId: string): HttpSessionApi {
  const root = `${baseUrl.replace(/\/+$/, '')}/api/sessions`

  async function request(path: string, body?: object, method = body ? 'POST' : 'GET'): Promise<Session> {
    let response: Response
    try {
      response = await fetch(root + path, {
        method,
        headers: {
          'X-Player-Id': playerId,
          ...(body && { 'Content-Type': 'application/json' }),
        },
        body: body && JSON.stringify(body),
        signal: method === 'GET' ? AbortSignal.timeout(READ_TIMEOUT_MS) : undefined,
      })
    } catch {
      throw unavailable()
    }
    if (response.ok) {
      return (await response.json()) as Session
    }
    if (response.status === 404) {
      throw new ApiError('not-found', 'Sessão não encontrada')
    }
    if ([400, 403, 409].includes(response.status)) {
      const problem = (await response.json().catch(() => ({}))) as { detail?: string }
      throw new ApiError('invalid', problem.detail ?? 'Dados inválidos')
    }
    throw unavailable()
  }

  return {
    create: (teamSize, hostNickname) => request('', { teamSize, hostNickname }),
    finishMatch: (code) => request(`/${encodeURIComponent(code)}/match/finish`, undefined, 'POST'),
    changeTeamSize: (code, teamSize) => request(`/${encodeURIComponent(code)}/team-size`, { teamSize }),
    join: (code, nickname) => request(`/${encodeURIComponent(code)}/participants`, { nickname }),
    startMatch: (code, durationMinutes, goalLimit) =>
      request(`/${encodeURIComponent(code)}/match`, { durationMinutes, goalLimit }),
    addGoal: (code, player) => request(`/${encodeURIComponent(code)}/match/goals`, { player }),
    addAssist: (code, player) => request(`/${encodeURIComponent(code)}/match/assists`, { player }),
    removeGoal: (code, goalId) =>
      request(`/${encodeURIComponent(code)}/match/goals/${goalId}`, undefined, 'DELETE'),
    removeAssist: (code, goalId) =>
      request(`/${encodeURIComponent(code)}/match/goals/${goalId}/assist`, undefined, 'DELETE'),
    find: (code) => request(`/${encodeURIComponent(code)}`),
  }
}

function unavailable() {
  return new ApiError('unavailable', 'Não foi possível falar com o servidor')
}
