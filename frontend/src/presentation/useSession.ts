import { useCallback, useEffect, useState } from 'react'
import type { ApiError, SessionFeed } from '../domain/ports'
import type { Session } from '../domain/session'

export function useSession(feed: SessionFeed, code: string) {
  const [session, setSession] = useState<Session>()
  const [error, setError] = useState<ApiError>()
  const [revision, setRevision] = useState(0)

  useEffect(
    () =>
      feed.watch(
        code,
        (next) => {
          setSession(next)
          setError(undefined)
        },
        setError,
      ),
    [feed, code, revision],
  )

  /** Aplica um estado recém-recebido e descarta atualizações pedidas antes dele. */
  const replace = useCallback((next: Session) => {
    setSession(next)
    setError(undefined)
    setRevision((current) => current + 1)
  }, [])

  return { session, error, replace }
}
