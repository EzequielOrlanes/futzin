export const DEFAULT_TEAM_SIZE = 5
export const MIN_TEAM_SIZE = 1
export const MAX_TEAM_SIZE = 11
export const NICKNAME_MAX_LENGTH = 20
export const CODE_LENGTH = 6

export type Team = 'red' | 'blue'

export const TEAM_NAMES: Record<Team, string> = { red: 'Vermelho', blue: 'Azul' }

export interface Participant {
  /** Número público na sessão, usado para citar o jogador nos lances. */
  number: number
  nickname: string
  you: boolean
  host: boolean
}

export const DEFAULT_MATCH_MINUTES = 10
export const MAX_MATCH_MINUTES = 90
export const MAX_GOAL_LIMIT = 20

export interface Goal {
  id: number
  team: Team
  scorer: number
  assistant: number | null
}

/** A troca feita entre o campo e a reserva ao fim de uma partida. */
export interface Rotation {
  loser: Team
  /** A partida empatou e o perdedor foi sorteado. */
  drawn: boolean
  entered: number[]
  left: number[]
}

export interface Match {
  startedAt: string
  durationSeconds: number
  /** Calculado pelo servidor no momento da resposta. */
  remainingMillis: number
  /** Nulo quando a partida não tem limite de gols. */
  goalLimit: number | null
  /** Um time atingiu o limite: a partida aguarda o anfitrião encerrá-la. */
  goalLimitReached: boolean
  redScore: number
  blueScore: number
  goals: Goal[]
  finished: boolean
  rotation: Rotation | null
}

/** A sessão vista por este jogador, como o back a envia. */
export interface Session {
  code: string
  youAreHost: boolean
  teamSize: number
  red: Participant[]
  blue: Participant[]
  queue: Participant[]
  match?: Match | null
}

export type Spot = { kind: 'team'; team: Team } | { kind: 'queue'; position: number }

/** Onde este jogador está; vazio se ainda não entrou. */
export function findYourSpot(session: Session): Spot | undefined {
  for (const team of ['red', 'blue'] as const) {
    if (session[team].some((participant) => participant.you)) {
      return { kind: 'team', team }
    }
  }
  const index = session.queue.findIndex((participant) => participant.you)
  return index < 0 ? undefined : { kind: 'queue', position: index + 1 }
}

/** Converte o que foi digitado em um código válido; vazio se não for possível. */
export function parseCode(input: string): string | undefined {
  const code = input.trim().toUpperCase()
  return new RegExp(`^[A-Z0-9]{${CODE_LENGTH}}$`).test(code) ? code : undefined
}

/** Formata como mm:ss, arredondando para cima: 00:00 só aparece quando o tempo acaba. */
export function formatClock(millis: number): string {
  const seconds = Math.ceil(Math.max(0, millis) / 1000)
  const two = (value: number) => String(value).padStart(2, '0')
  return `${two(Math.floor(seconds / 60))}:${two(seconds % 60)}`
}

export function findParticipant(session: Session, number: number): Participant | undefined {
  return [...session.red, ...session.blue, ...session.queue].find((participant) => participant.number === number)
}

export function statsOf(match: Match | null | undefined, number: number): { goals: number; assists: number } {
  const goals = match?.goals ?? []
  return {
    goals: goals.filter((goal) => goal.scorer === number).length,
    assists: goals.filter((goal) => goal.assistant === number).length,
  }
}

/** Cada um altera os próprios lances; o anfitrião altera os de qualquer jogador. */
export function canEdit(session: Session, number: number): boolean {
  return session.youAreHost || findParticipant(session, number)?.you === true
}

/** Se há um gol de colega sem assistência para este jogador receber o crédito. */
export function canAssist(match: Match, team: Team, number: number): boolean {
  return match.goals.some((goal) => goal.team === team && goal.scorer !== number && goal.assistant === null)
}

export function sessionPath(code: string): string {
  return `/j/${code}`
}

export function codeFromPath(path: string): string | undefined {
  const match = /^\/j\/([^/]+)\/?$/.exec(path)
  return match ? parseCode(match[1]) : undefined
}

export function inviteUrl(baseUrl: string, code: string): string {
  return baseUrl.replace(/\/+$/, '') + sessionPath(code)
}

/** Um link para o próprio aparelho não abre no celular de outra pessoa. */
export function isOnlyLocalUrl(url: string): boolean {
  return ['localhost', '127.0.0.1', '[::1]'].includes(new URL(url).hostname)
}
