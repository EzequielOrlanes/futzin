import { useEffect, useState } from 'react'
import type { Notifications, SessionApi, SessionFeed } from '../domain/ports'
import { codeFromPath } from '../domain/session'
import { HomeScreen } from './screens/HomeScreen'
import { SessionScreen } from './screens/SessionScreen'

export interface AppProps {
  api: SessionApi
  feed: SessionFeed
  notifications: Notifications
  /** Endereço do front usado no link do QR. */
  publicUrl: string
}

export function App({ api, feed, notifications, publicUrl }: AppProps) {
  const [path, setPath] = useState(window.location.pathname)

  useEffect(() => {
    const onPopState = () => setPath(window.location.pathname)
    window.addEventListener('popstate', onPopState)
    return () => window.removeEventListener('popstate', onPopState)
  }, [])

  function navigate(next: string) {
    window.history.pushState(null, '', next)
    setPath(next)
  }

  const code = codeFromPath(path)
  return code ? (
    <SessionScreen
      key={code}
      code={code}
      api={api}
      feed={feed}
      notifications={notifications}
      publicUrl={publicUrl}
      navigate={navigate}
    />
  ) : (
    <HomeScreen api={api} navigate={navigate} />
  )
}
