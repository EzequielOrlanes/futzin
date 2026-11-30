const KEY = 'futzin.playerId'

/**
 * Identificador anônimo deste aparelho, usado para recuperar a mesma vaga. Usa getRandomValues
 * porque randomUUID não existe em páginas abertas por HTTP no IP da rede local.
 */
export function loadPlayerId(storage: Storage): string {
  const saved = storage.getItem(KEY)
  if (saved) {
    return saved
  }
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  const id = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('')
  storage.setItem(KEY, id)
  return id
}
