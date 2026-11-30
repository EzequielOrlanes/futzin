import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createHttpSessionApi } from './data/httpSessionApi'
import { loadPlayerId } from './data/playerId'
import { createPollingSessionFeed } from './data/pollingSessionFeed'
import { createWebPush } from './data/webPush'
import { App } from './presentation/App'
import './presentation/styles.css'

const playerId = loadPlayerId(localStorage)
const apiUrl = import.meta.env.VITE_API_URL ?? ''
// Sem VITE_API_URL, a API é chamada no próprio endereço do front (proxy do Vite no ambiente local).
const api = createHttpSessionApi(apiUrl, playerId)
const notifications = createWebPush(apiUrl, playerId)
const feed = createPollingSessionFeed(api.find)
const publicUrl = import.meta.env.VITE_PUBLIC_URL || window.location.origin

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App api={api} feed={feed} notifications={notifications} publicUrl={publicUrl} />
  </StrictMode>,
)
