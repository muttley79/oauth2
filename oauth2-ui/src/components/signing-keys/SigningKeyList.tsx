import { useState } from 'react';
import { Table, Button, Badge, Modal, Form, Alert } from 'react-bootstrap';
import {
  useSigningKeys,
  useGenerateKey,
  useActivateKey,
  useDeleteKey,
} from '../../hooks/useSigningKeys';
import { LoadingSpinner } from '../common/LoadingSpinner';
import { ErrorAlert } from '../common/ErrorAlert';
import { ConfirmDialog } from '../common/ConfirmDialog';
import { extractApiError } from '../../utils/apiError';

export function SigningKeyList() {
  const { data: keys, isLoading, error } = useSigningKeys();
  const generateKey = useGenerateKey();
  const activateKey = useActivateKey();
  const deleteKey = useDeleteKey();
  const [showGenerate, setShowGenerate] = useState(false);
  const [newKid, setNewKid] = useState('');
  const [activateNew, setActivateNew] = useState(false);
  const [deleteKid, setDeleteKid] = useState<string | null>(null);
  const [actionError, setActionError] = useState('');

  if (isLoading) return <LoadingSpinner />;
  if (error) return <ErrorAlert message="Failed to load signing keys" />;

  const handleGenerate = async () => {
    if (!newKid) return;
    try {
      await generateKey.mutateAsync({ kid: newKid, activate: activateNew });
      setShowGenerate(false);
      setNewKid('');
      setActivateNew(false);
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to generate key'));
    }
  };

  const handleActivate = async (kid: string) => {
    setActionError('');
    try {
      await activateKey.mutateAsync(kid);
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to activate key'));
    }
  };

  const handleDelete = async (kid: string) => {
    setActionError('');
    try {
      await deleteKey.mutateAsync(kid);
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to delete key'));
    }
  };

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="page-title mb-0">Signing Keys</h2>
        <Button variant="primary" onClick={() => { setActionError(''); setShowGenerate(true); }}>
          Generate Key
        </Button>
      </div>

      {actionError && (
        <Alert variant="danger" dismissible onClose={() => setActionError('')}>
          {actionError}
        </Alert>
      )}

      <Table striped hover responsive className="table-styled">
        <thead>
          <tr>
            <th>Kid</th>
            <th>Algorithm</th>
            <th>Status</th>
            <th>Created By</th>
            <th>Created</th>
            <th style={{ width: '180px' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {keys?.map((key) => (
            <tr key={key.kid}>
              <td>{key.kid}</td>
              <td>{key.algorithm}</td>
              <td>
                <Badge bg={key.active ? 'success' : 'secondary'}>
                  {key.active ? 'Active' : 'Inactive'}
                </Badge>
              </td>
              <td>{key.createdBy ?? <span className="text-muted">-</span>}</td>
              <td>{new Date(key.createdAt).toLocaleString()}</td>
              <td>
                {!key.active && (
                  <>
                    <Button
                      size="sm"
                      variant="outline-success"
                      className="me-2"
                      onClick={() => handleActivate(key.kid)}
                    >
                      Activate
                    </Button>
                    <Button
                      size="sm"
                      variant="outline-danger"
                      onClick={() => setDeleteKid(key.kid)}
                    >
                      Delete
                    </Button>
                  </>
                )}
                {key.active && <span className="text-muted">Active key</span>}
              </td>
            </tr>
          ))}
          {keys?.length === 0 && (
            <tr>
              <td colSpan={6} className="text-center text-muted">
                No signing keys configured
              </td>
            </tr>
          )}
        </tbody>
      </Table>

      {/* Generate Key Modal */}
      <Modal show={showGenerate} onHide={() => setShowGenerate(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title>Generate Signing Key</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          <Form.Group className="mb-3">
            <Form.Label>Key ID (kid)</Form.Label>
            <Form.Control
              type="text"
              value={newKid}
              onChange={(e) => setNewKid(e.target.value)}
              placeholder="e.g. key-2024-01"
            />
          </Form.Group>
          <Form.Check
            type="switch"
            label="Set as active key"
            checked={activateNew}
            onChange={(e) => setActivateNew(e.target.checked)}
          />
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={() => setShowGenerate(false)}>
            Cancel
          </Button>
          <Button variant="primary" onClick={handleGenerate} disabled={!newKid}>
            Generate
          </Button>
        </Modal.Footer>
      </Modal>

      <ConfirmDialog
        show={!!deleteKid}
        title="Delete Signing Key"
        message="Are you sure you want to delete this signing key? Tokens signed with it will no longer be verifiable."
        onConfirm={() => {
          if (deleteKid) handleDelete(deleteKid);
          setDeleteKid(null);
        }}
        onCancel={() => setDeleteKid(null)}
        confirmLabel="Delete"
      />
    </>
  );
}
