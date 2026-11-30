import type { Session } from './session'

export interface SessionApi {
  /** Sem apelido, o anfitrião apenas organiza. */
  create(teamSize: number, hostNickname?: string): Promise<Session>
  join(code: string, nickname: string): Promise<Session>
  /** Sem limite de gols, a partida só acaba pelo tempo ou pelo anfitrião. */
  startMatch(code: string, durationMinutes: number, goalLimit?: number): Promise<Session>
  finishMatch(code: string): Promise<Session>
  changeTeamSize(code: string, teamSize: number): Promise<Session>
  addGoal(code: string, player: number): Promise<Session>
  addAssist(code: string, player: number): Promise<Session>
  removeGoal(code: string, goalId: number): Promise<Session>
  removeAssist(code: string, goalId: number): Promise<Session>
}

/** `ask`: ainda não autorizado; `blocked`: recusado nas configurações do navegador. */
export type NotificationStatus = 'unsupported' | 'blocked' | 'ask' | 'granted'

export interface Notifications {
  status(): NotificationStatus
  /** Pede a permissão, se preciso, e inscreve este aparelho nos avisos da sessão. */
  enable(code: string): Promise<void>
}

export interface SessionFeed {
  /**
   * Entrega o estado da sessão agora e a cada atualização.
   *
   * @returns função que encerra o acompanhamento
   */
  watch(code: string, onSession: (session: Session) => void, onError: (error: ApiError) => void): () => void
}

export type ApiErrorKind = 'not-found' | 'invalid' | 'unavailable'

export class ApiError extends Error {
  readonly kind: ApiErrorKind

  constructor(kind: ApiErrorKind, message: string) {
    super(message)
    this.name = 'ApiError'
    this.kind = kind
  }
}
