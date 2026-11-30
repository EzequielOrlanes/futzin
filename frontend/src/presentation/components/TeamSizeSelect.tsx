import { MAX_TEAM_SIZE, MIN_TEAM_SIZE } from '../../domain/session'

const SIZES = Array.from({ length: MAX_TEAM_SIZE - MIN_TEAM_SIZE + 1 }, (_, index) => MIN_TEAM_SIZE + index)

interface Props {
  value: number
  disabled?: boolean
  onChange: (teamSize: number) => void
}

export function TeamSizeSelect({ value, disabled, onChange }: Props) {
  return (
    <label>
      Jogadores por time
      <select value={value} disabled={disabled} onChange={(event) => onChange(Number(event.target.value))}>
        {SIZES.map((size) => (
          <option key={size} value={size}>
            {size} x {size}
          </option>
        ))}
      </select>
    </label>
  )
}
