import { ApiError, type SessionFeed } from '../domain/ports'
import type { Session } from '../domain/session'

export const POLL_INTERVAL_MS = 1_500

/** Acompanha a sessão consultando o back de tempos em tempos, uma consulta por vez. */
export function createPollingSessionFeed(
  find: (code: string) => Promise<Session>,
  intervalMs = POLL_INTERVAL_MS,
): SessionFeed {
  return {
    watch(code, onSession, onError) {
      let stopped = false
      let timer: ReturnType<typeof setTimeout> | undefined

      async function poll() {
        try {
          const session = await find(code)
          if (!stopped) onSession(session)
        } catch (error) {
          if (!stopped) {
            onError(error instanceof ApiError ? error : new ApiError('unavailable', 'Falha ao atualizar'))
          }
        }
        if (!stopped) timer = setTimeout(poll, intervalMs)
      }

      void poll()

      return () => {
        stopped = true
        clearTimeout(timer)
      }
    },
  }
}
