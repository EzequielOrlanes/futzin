import { QRCodeSVG } from 'qrcode.react'
import { inviteUrl, isOnlyLocalUrl } from '../../domain/session'

export function Invite({ publicUrl, code }: { publicUrl: string; code: string }) {
  const url = inviteUrl(publicUrl, code)
  return (
    <section className="card invite">
      <p>Aponte a câmera para entrar</p>
      <QRCodeSVG value={url} size={220} marginSize={2} title="QR code do convite" />
      <p className="code">{code}</p>
      <p className="link">{url}</p>
      {isOnlyLocalUrl(url) && (
        <p role="alert" className="warning">
          Este link só funciona neste computador. Abra o app pelo IP da rede para outros celulares entrarem.
        </p>
      )}
    </section>
  )
}
