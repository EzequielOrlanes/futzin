import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ApiError, type NotificationStatus } from '../../domain/ports'
import { NotificationButton } from './NotificationButton'

async function setup(status: NotificationStatus, enable = vi.fn(async (_code: string) => {})) {
  await act(async () => {
    render(<NotificationButton code="FUT123" notifications={{ status: () => status, enable }} />)
  })
  return enable
}

const click = () =>
  act(async () => {
    fireEvent.click(screen.getByRole('button', { name: 'Ativar avisos' }))
  })

describe('NotificationButton', () => {
  it('pede a permissão somente ao toque', async () => {
    const enable = await setup('ask')
    expect(enable).not.toHaveBeenCalled()

    await click()

    expect(enable).toHaveBeenCalledWith('FUT123')
    expect(screen.getByText('🔔 Avisos ativados')).toBeInTheDocument()
  })

  it('inscreve sozinho quem já autorizou', async () => {
    const enable = await setup('granted')

    expect(enable).toHaveBeenCalledWith('FUT123')
    expect(screen.getByText('🔔 Avisos ativados')).toBeInTheDocument()
  })

  it('mostra a falha e permite tentar de novo', async () => {
    await setup('ask', vi.fn().mockRejectedValue(new ApiError('invalid', 'Não deu')))

    await click()

    expect(screen.getByRole('alert')).toHaveTextContent('Não deu')
    expect(screen.getByRole('button', { name: 'Ativar avisos' })).toBeEnabled()
  })

  it.each([
    ['unsupported', 'indisponíveis'],
    ['blocked', 'bloqueados'],
  ] as const)('explica a situação %s', async (status, text) => {
    await setup(status)

    expect(screen.getByText(new RegExp(text))).toBeInTheDocument()
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })
})
