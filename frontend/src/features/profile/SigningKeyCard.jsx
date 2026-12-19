import { useState } from 'react'
import { Download, KeyRound } from 'lucide-react'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Checkbox } from '../../components/Checkbox.jsx'
import { HashText } from '../../components/HashText.jsx'
import { Modal } from '../../components/Modal.jsx'
import { StatusPill } from '../../components/StatusPill.jsx'
import { updateSigningKey } from '../../api/users.js'
import { useToast } from '../../hooks/useToast.js'
import { generateSigningKeyPair } from '../../lib/cryptoKeys.js'
import { downloadText } from '../../lib/download.js'

const PRIVATE_KEY_FILENAME = 'infoveri-signing-key-private.pem'
const PUBLIC_KEY_FILENAME = 'infoveri-public-key.pem'

export function SigningKeyCard({ user, onUserUpdated }) {
  const { toast } = useToast()
  const [publicKeyPem, setPublicKeyPem] = useState(null)
  const [rotateOpen, setRotateOpen] = useState(false)
  const [acknowledged, setAcknowledged] = useState(false)
  const [rotating, setRotating] = useState(false)
  const [rotateError, setRotateError] = useState(null)
  const fingerprint = user?.keyFingerprint ?? null
  const hasKey = Boolean(fingerprint)

  function closeRotate() {
    if (rotating) return
    setRotateOpen(false)
    setAcknowledged(false)
    setRotateError(null)
  }

  async function handleRotate() {
    if (!acknowledged || rotating) return
    setRotating(true)
    setRotateError(null)
    try {
      const pair = await generateSigningKeyPair()
      await updateSigningKey({ publicKeyPem: pair.publicKeyPem })
      setPublicKeyPem(pair.publicKeyPem)
      downloadText(pair.privateKeyPem, PRIVATE_KEY_FILENAME, 'application/x-pem-file')
      await onUserUpdated?.()
      setRotateOpen(false)
      setAcknowledged(false)
      toast({
        tone: 'success',
        title: 'Signing key rotated',
        description: 'The private key was downloaded to this device. Store it safely; it cannot be recovered.',
      })
    } catch (error) {
      setRotateError(error?.message || 'Unable to rotate the signing key. Try again.')
    } finally {
      setRotating(false)
    }
  }

  function handleDownloadPublicKey() {
    if (!publicKeyPem) return
    downloadText(publicKeyPem, PUBLIC_KEY_FILENAME, 'application/x-pem-file')
  }

  return (
    <Card
      title="Digital signing key"
      description="Documents you sign are verified against your registered public key."
    >
      <div className="flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-small font-semibold text-text-muted">Key fingerprint</span>
          {hasKey ? <StatusPill status="ACTIVE" /> : <StatusPill label="Not set" tone="neutral" />}
        </div>

        {hasKey ? (
          <div className="rounded-control border border-border bg-surface-nav px-3.5 py-3">
            <HashText hash={fingerprint} full label="Copy key fingerprint" />
          </div>
        ) : (
          <p className="rounded-control border border-border bg-surface-nav px-3.5 py-3 text-small text-text-muted">
            No signing key is registered yet. Rotate key to create one in your browser.
          </p>
        )}

        <p className="text-small text-text-muted">
          The private key is generated in your browser, downloads once to your device, and is never uploaded or
          stored by Infoveri.
        </p>

        <div className="flex flex-row flex-wrap gap-2">
          <Button variant="secondary" onClick={() => setRotateOpen(true)} className="flex-1 sm:flex-none">
            <KeyRound className="size-4" aria-hidden="true" />
            Rotate key
          </Button>
          <Button
            variant="secondary"
            onClick={handleDownloadPublicKey}
            disabled={!publicKeyPem}
            className="flex-1 sm:flex-none"
          >
            <Download className="size-4" aria-hidden="true" />
            Download public key
          </Button>
        </div>
        {!publicKeyPem ? (
          <p className="text-small text-text-faint">
            The public key file is available in the session where you rotate the key; after that the server
            stores only its fingerprint.
          </p>
        ) : null}
      </div>

      <Modal
        open={rotateOpen}
        onOpenChange={(open) => {
          if (!open) closeRotate()
          else setRotateOpen(true)
        }}
        title="Rotate signing key"
        description="Replace your registered public key with a new RSA key pair generated in this browser."
        size="md"
        footer={
          <>
            <Button variant="secondary" className="flex-1 sm:flex-none" onClick={closeRotate} disabled={rotating}>
              Cancel
            </Button>
            <Button
              className="flex-1 sm:flex-none"
              onClick={handleRotate}
              loading={rotating}
              disabled={!acknowledged}
            >
              Rotate key
            </Button>
          </>
        }
      >
        <ol className="flex list-decimal flex-col gap-1.5 pl-5 text-body text-text-muted">
          <li>A new RSA 2048 key pair is generated inside your browser.</li>
          <li>Only the public key is sent to the server; its fingerprint is updated.</li>
          <li>The private key file downloads to your device. Infoveri never receives or stores it.</li>
        </ol>

        {rotateError ? (
          <Alert tone="error" className="mt-3">
            {rotateError}
          </Alert>
        ) : null}

        <div className="mt-4">
          <Checkbox
            label="I understand that the private key cannot be recovered if I lose the file"
            checked={acknowledged}
            onChange={(event) => setAcknowledged(event.target.checked)}
            disabled={rotating}
          />
        </div>
      </Modal>
    </Card>
  )
}
