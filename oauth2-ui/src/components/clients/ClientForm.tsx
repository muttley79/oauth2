import { useState, useRef, useEffect, FormEvent, ChangeEvent } from 'react';
import { Form, Button, Alert, Card, Modal } from 'react-bootstrap';
import { useNavigate, useParams } from 'react-router-dom';
import { useClient, useCreateClient, useUpdateClient } from '../../hooks/useClients';
import { LoadingSpinner } from '../common/LoadingSpinner';
import { computeFingerprint, formatFingerprint } from '../../utils/certFingerprint';
import { parseCertificate, type CertificateInfo } from '../../utils/certParser';
import { extractApiError } from '../../utils/apiError';
import { readCertificateFile } from '../../utils/certImport';
import { CertificateDetails } from './CertificateDetails';
import { ScopeInput } from './ScopeInput';

export function ClientForm() {
  const { id } = useParams<{ id: string }>();
  const isEdit = !!id;
  const navigate = useNavigate();
  const { data: existing, isLoading } = useClient(id ?? '');
  const createClient = useCreateClient();
  const updateClient = useUpdateClient();

  const [clientId, setClientId] = useState('');
  const [clientName, setClientName] = useState('');
  const [certFingerprint, setCertFingerprint] = useState('');
  const [scopes, setScopes] = useState('');
  const [enabled, setEnabled] = useState(true);
  const [tokenTtl, setTokenTtl] = useState('');
  const [error, setError] = useState('');
  const [initialized, setInitialized] = useState(false);

  const originalFingerprintRef = useRef('');

  const [showPem, setShowPem] = useState(false);
  const [pemText, setPemText] = useState('');
  const [pemStatus, setPemStatus] = useState<'idle' | 'success' | 'error'>('idle');
  const [certDetails, setCertDetails] = useState<CertificateInfo | null>(null);
  const [showCertConfirm, setShowCertConfirm] = useState(false);

  const [pendingPfxFile, setPendingPfxFile] = useState<File | null>(null);
  const [showPasswordModal, setShowPasswordModal] = useState(false);
  const [pfxPassword, setPfxPassword] = useState('');
  const [pfxError, setPfxError] = useState('');
  const fileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (isEdit && existing && !initialized) {
      setClientId(existing.clientId);
      setClientName(existing.clientName);
      const fp = formatFingerprint(existing.certFingerprintSha256);
      setCertFingerprint(fp);
      originalFingerprintRef.current = fp;
      setScopes(existing.scopes ?? '');
      setEnabled(existing.enabled);
      setTokenTtl(existing.tokenTtlSeconds?.toString() ?? '');
      if (existing.certPem) {
        setPemText(existing.certPem);
        setShowPem(true);
        setPemStatus('success');
        try { setCertDetails(parseCertificate(existing.certPem)); } catch { /* ignore */ }
      }
      setInitialized(true);
    }
  }, [isEdit, existing, initialized]);

  if (isEdit && isLoading) return <LoadingSpinner />;

  const handlePemChange = async (value: string) => {
    setPemText(value);
    setCertDetails(null);
    if (!value.trim()) {
      setPemStatus('idle');
      return;
    }
    try {
      const fp = await computeFingerprint(value);
      setCertFingerprint(fp);
      setPemStatus('success');
      try { setCertDetails(parseCertificate(value)); } catch { /* parse failed, fingerprint still OK */ }
    } catch {
      setPemStatus('error');
    }
  };

  const handleTogglePem = () => {
    setShowPem(!showPem);
  };

  const handleFileSelect = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    // Reset file input so the same file can be re-selected
    e.target.value = '';

    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    if (ext === 'pfx' || ext === 'p12') {
      setPendingPfxFile(file);
      setPfxPassword('');
      setPfxError('');
      setShowPasswordModal(true);
    } else {
      importFile(file);
    }
  };

  const importFile = async (file: File, password?: string) => {
    try {
      const pem = await readCertificateFile(file, password);
      setShowPem(true);
      handlePemChange(pem);
      if (password !== undefined) {
        setShowPasswordModal(false);
        setPendingPfxFile(null);
      }
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Failed to read certificate file';
      if (password !== undefined) {
        setPfxError(msg);
      } else {
        setPemStatus('error');
      }
    }
  };

  const handlePfxSubmit = () => {
    if (!pendingPfxFile) return;
    setPfxError('');
    importFile(pendingPfxFile, pfxPassword);
  };

  const handlePfxModalClose = () => {
    setShowPasswordModal(false);
    setPendingPfxFile(null);
    setPfxPassword('');
    setPfxError('');
  };

  const doSave = async () => {
    setError('');
    try {
      if (isEdit) {
        await updateClient.mutateAsync({
          id: id!,
          data: {
            clientName,
            certFingerprintSha256: certFingerprint,
            certPem: pemText || undefined,
            scopes: scopes || undefined,
            enabled,
            tokenTtlSeconds: tokenTtl ? parseInt(tokenTtl) : undefined,
          },
        });
      } else {
        await createClient.mutateAsync({
          clientId,
          clientName,
          certFingerprintSha256: certFingerprint,
          certPem: pemText || undefined,
          scopes: scopes || undefined,
          enabled,
          tokenTtlSeconds: tokenTtl ? parseInt(tokenTtl) : undefined,
        });
      }
      navigate('/clients');
    } catch (err: unknown) {
      setError(extractApiError(err, 'Failed to save client'));
    }
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (isEdit && certFingerprint !== originalFingerprintRef.current) {
      setShowCertConfirm(true);
      return;
    }
    doSave();
  };

  return (
    <Card style={{ maxWidth: 600 }} className="mx-auto">
      <Card.Body>
        <Card.Title>{isEdit ? 'Edit Client' : 'Create Client'}</Card.Title>
        {error && <Alert variant="danger">{error}</Alert>}
        <Form onSubmit={handleSubmit}>
          <Form.Group className="mb-3">
            <Form.Label>Client ID</Form.Label>
            <div className="d-flex gap-2">
              <Form.Control
                type="text"
                value={clientId}
                onChange={(e) => setClientId(e.target.value)}
                required
                disabled={isEdit}
              />
              {!isEdit && (
                <Button
                  variant="outline-secondary"
                  onClick={() => setClientId(crypto.randomUUID())}
                  tabIndex={-1}
                >
                  UUID
                </Button>
              )}
            </div>
          </Form.Group>
          <Form.Group className="mb-3">
            <Form.Label>Client Name</Form.Label>
            <Form.Control
              type="text"
              value={clientName}
              onChange={(e) => setClientName(e.target.value)}
              required
            />
          </Form.Group>
          <Form.Group className="mb-3">
            <Form.Label>Certificate SHA-256 Fingerprint</Form.Label>
            <Form.Control
              type="text"
              value={certFingerprint}
              onChange={(e) => setCertFingerprint(e.target.value)}
              required
              placeholder="AA:BB:CC:... or hex-encoded SHA-256"
            />
            <div className="mt-1 d-flex gap-3 align-items-center">
              <Button
                variant="link"
                size="sm"
                className="p-0 text-decoration-none"
                onClick={handleTogglePem}
              >
                {showPem ? 'Hide PEM input' : 'Paste PEM Certificate'}
              </Button>
              <Button
                variant="link"
                size="sm"
                className="p-0 text-decoration-none"
                onClick={() => fileInputRef.current?.click()}
              >
                Import Certificate File
              </Button>
              <input
                ref={fileInputRef}
                type="file"
                accept=".pem,.crt,.cer,.pfx,.p12"
                className="d-none"
                onChange={handleFileSelect}
              />
            </div>
            <div className="mt-2" style={{ display: showPem ? undefined : 'none' }}>
              <Form.Control
                as="textarea"
                rows={8}
                className="pem-textarea"
                placeholder={"-----BEGIN CERTIFICATE-----\n...\n-----END CERTIFICATE-----"}
                value={pemText}
                onChange={(e) => handlePemChange(e.target.value)}
              />
              {pemStatus === 'success' && (
                <div className="text-success small mt-1">
                  <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className="me-1">
                    <polyline points="20 6 9 17 4 12"/>
                  </svg>
                  Fingerprint computed from certificate
                </div>
              )}
              {pemStatus === 'error' && (
                <div className="text-danger small mt-1">
                  Invalid PEM certificate — could not compute fingerprint
                </div>
              )}
            </div>
            {pemStatus === 'success' && certDetails && (
              <CertificateDetails info={certDetails} />
            )}
          </Form.Group>
          <ScopeInput value={scopes} onChange={setScopes} />
          <Form.Group className="mb-3">
            <Form.Label>Token TTL (seconds, blank for default)</Form.Label>
            <Form.Control
              type="number"
              value={tokenTtl}
              onChange={(e) => setTokenTtl(e.target.value)}
            />
          </Form.Group>
          <Form.Check
            type="switch"
            label="Enabled"
            checked={enabled}
            onChange={(e) => setEnabled(e.target.checked)}
            className="mb-3"
          />
          <div className="d-flex gap-2">
            <Button type="submit" variant="primary">
              {isEdit ? 'Save Changes' : 'Create Client'}
            </Button>
            <Button variant="secondary" onClick={() => navigate('/clients')}>
              Cancel
            </Button>
          </div>
        </Form>
      </Card.Body>
      <Modal show={showCertConfirm} onHide={() => setShowCertConfirm(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title>Certificate Changed</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          The client certificate has been changed. Are you sure you want to save?
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={() => setShowCertConfirm(false)}>
            Cancel
          </Button>
          <Button variant="danger" onClick={() => { setShowCertConfirm(false); doSave(); }}>
            Save Changes
          </Button>
        </Modal.Footer>
      </Modal>
      <Modal show={showPasswordModal} onHide={handlePfxModalClose} centered>
        <Modal.Header closeButton>
          <Modal.Title>PFX Password</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          <Form.Group>
            <Form.Label>Enter password for <strong>{pendingPfxFile?.name}</strong></Form.Label>
            <Form.Control
              type="password"
              value={pfxPassword}
              onChange={(e) => { setPfxPassword(e.target.value); setPfxError(''); }}
              onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); handlePfxSubmit(); } }}
              autoFocus
            />
            {pfxError && <div className="text-danger small mt-2">{pfxError}</div>}
          </Form.Group>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={handlePfxModalClose}>
            Cancel
          </Button>
          <Button variant="primary" onClick={handlePfxSubmit}>
            Import
          </Button>
        </Modal.Footer>
      </Modal>
    </Card>
  );
}
