import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { Session } from '../../domain/session'
import { match } from '../testing'
import { GoalFeed } from './GoalFeed'

const session: Session = {
  code: 'FUT123',
  youAreHost: false,
teamSize: 5,
  red: [
    { number: 1, nickname: 'Ana', you: false, host: false },
    { number: 3, nickname: 'Caio', you: false, host: false },
  ],
  blue: [],
  queue: [],
}

describe('GoalFeed', () => {
  it('lista os gols do mais recente ao mais antigo, com a assistência', () => {
    render(
      <GoalFeed
        session={{
          ...session,
          match: match({
            goals: [
              { id: 1, team: 'red', scorer: 1, assistant: 3 },
              { id: 2, team: 'red', scorer: 3, assistant: null },
            ],
          }),
        }}
      />,
    )

    const items = screen.getAllByRole('listitem')
    expect(items[0]).toHaveTextContent('Caio')
    expect(items[1]).toHaveTextContent('AnaAssistência de Caio')
  })

  it('não aparece sem gols', () => {
    render(<GoalFeed session={{ ...session, match: match() }} />)

    expect(screen.queryByRole('region')).not.toBeInTheDocument()
  })
})
