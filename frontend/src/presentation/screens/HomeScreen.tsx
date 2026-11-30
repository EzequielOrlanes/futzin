import { useState, type FormEvent } from 'react'
import type { SessionApi } from '../../domain/ports'
import {
  CODE_LENGTH,
  DEFAULT_TEAM_SIZE,
  NICKNAME_MAX_LENGTH,
  parseCode,
  sessionPath,
} from '../../domain/session'
import { TeamSizeSelect } from '../components/TeamSizeSelect'

export function HomeScreen({ api, navigate }: { api: SessionApi; navigate: (path: string) => void }) {
  const [plays, setPlays] = useState(true)
  const [teamSize, setTeamSize] = useState(DEFAULT_TEAM_SIZE)
  const [nickname, setNickname] = useState('')
  const [code, setCode] = useState('')
  const [creating, setCreating] = useState(false)
  const [createError, setCreateError] = useState('')
  const [codeError, setCodeError] = useState('')

  async function create(event: FormEvent) {
    event.preventDefault()
    if (plays && !nickname.trim()) {
      setCreateError('Informe seu apelido')
      return
    }
    setCreating(true)
    setCreateError('')
    try {
      const session = await api.create(teamSize, plays ? nickname.trim() : undefined)
      navigate(sessionPath(session.code))
    } catch (error) {
      setCreateError((error as Error).message)
      setCreating(false)
    }
  }

  function enter(event: FormEvent) {
    event.preventDefault()
    const parsed = parseCode(code)
    if (parsed) {
      navigate(sessionPath(parsed))
    } else {
      setCodeError(`O código tem ${CODE_LENGTH} letras ou números`)
    }
  }

  return (
    <main>
      <header className="hero">
        <span aria-hidden="true">⚽</span>
        <h1>futzin</h1>
        <p>Escaneie, sorteie os times e jogue.</p>
      </header>
      <form className="card highlight" onSubmit={create}>
        <h2>Criar partida</h2>
        <TeamSizeSelect value={teamSize} onChange={setTeamSize} />
        <label className="check">
          <input type="checkbox" checked={plays} onChange={(event) => setPlays(event.target.checked)} />
          Vou jogar
        </label>
        {plays && (
          <label>
            Seu apelido
            <input
              value={nickname}
              maxLength={NICKNAME_MAX_LENGTH}
              onChange={(event) => setNickname(event.target.value)}
            />
          </label>
        )}
        {createError && <p role="alert">{createError}</p>}
        <button disabled={creating}>{creating ? 'Criando…' : 'Criar partida'}</button>
      </form>

      <form className="card" onSubmit={enter}>
        <h2>Entrar com código</h2>
        <label>
          Código
          <input
            value={code}
            maxLength={CODE_LENGTH}
            autoCapitalize="characters"
            autoComplete="off"
            onChange={(event) => setCode(event.target.value)}
          />
        </label>
        {codeError && <p role="alert">{codeError}</p>}
        <button>Entrar</button>
      </form>
    </main>
  )
}
