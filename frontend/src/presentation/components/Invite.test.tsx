import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { Invite } from './Invite'

describe('Invite', () => {
  it('avisa quando o link só funciona no próprio computador', () => {
    render(<Invite publicUrl="http://localhost:5173" code="FUT123" />)

    expect(screen.getByRole('alert')).toHaveTextContent('só funciona neste computador')
  })

  it('não avisa quando o link usa o IP da rede', () => {
    render(<Invite publicUrl="http://192.168.0.10:5173" code="FUT123" />)

    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
