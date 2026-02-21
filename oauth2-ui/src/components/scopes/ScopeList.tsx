import { useState } from 'react';
import { Table, Button, Modal, Form, Alert } from 'react-bootstrap';
import {
  useScopes,
  useCreateScope,
  useUpdateScope,
  useDeleteScope,
} from '../../hooks/useScopes';
import { LoadingSpinner } from '../common/LoadingSpinner';
import { ErrorAlert } from '../common/ErrorAlert';
import { ConfirmDialog } from '../common/ConfirmDialog';
import { extractApiError } from '../../utils/apiError';
import { ScopeDefinition } from '../../types';

export function ScopeList() {
  const { data: scopes, isLoading, error } = useScopes();
  const createScope = useCreateScope();
  const updateScope = useUpdateScope();
  const deleteScope = useDeleteScope();

  const [showCreate, setShowCreate] = useState(false);
  const [newName, setNewName] = useState('');
  const [newAudience, setNewAudience] = useState('');
  const [newDescription, setNewDescription] = useState('');

  const [editScope, setEditScope] = useState<ScopeDefinition | null>(null);
  const [editAudience, setEditAudience] = useState('');
  const [editDescription, setEditDescription] = useState('');

  const [deleteName, setDeleteName] = useState<string | null>(null);
  const [actionError, setActionError] = useState('');

  if (isLoading) return <LoadingSpinner />;
  if (error) return <ErrorAlert message="Failed to load scopes" />;

  const handleCreate = async () => {
    if (!newName || !newAudience) return;
    setActionError('');
    try {
      await createScope.mutateAsync({
        name: newName,
        audience: newAudience,
        description: newDescription || undefined,
      });
      setShowCreate(false);
      setNewName('');
      setNewAudience('');
      setNewDescription('');
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to create scope'));
    }
  };

  const openEdit = (scope: ScopeDefinition) => {
    setEditScope(scope);
    setEditAudience(scope.audience);
    setEditDescription(scope.description ?? '');
    setActionError('');
  };

  const handleUpdate = async () => {
    if (!editScope) return;
    setActionError('');
    try {
      await updateScope.mutateAsync({
        name: editScope.name,
        data: {
          audience: editAudience || undefined,
          description: editDescription || undefined,
        },
      });
      setEditScope(null);
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to update scope'));
    }
  };

  const handleDelete = async (name: string) => {
    setActionError('');
    try {
      await deleteScope.mutateAsync(name);
    } catch (err: unknown) {
      setActionError(extractApiError(err, 'Failed to delete scope'));
    }
  };

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="page-title mb-0">Scopes</h2>
        <Button variant="primary" onClick={() => { setActionError(''); setShowCreate(true); }}>
          Add Scope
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
            <th>Name</th>
            <th>Audience</th>
            <th>Description</th>
            <th>Created By</th>
            <th style={{ width: '150px' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {scopes?.map((scope) => (
            <tr key={scope.name}>
              <td><code>{scope.name}</code></td>
              <td>{scope.audience}</td>
              <td>{scope.description}</td>
              <td>{scope.createdBy ?? <span className="text-muted">-</span>}</td>
              <td>
                <Button
                  size="sm"
                  variant="outline-primary"
                  className="me-2"
                  onClick={() => openEdit(scope)}
                >
                  Edit
                </Button>
                <Button
                  size="sm"
                  variant="outline-danger"
                  onClick={() => setDeleteName(scope.name)}
                >
                  Delete
                </Button>
              </td>
            </tr>
          ))}
          {scopes?.length === 0 && (
            <tr>
              <td colSpan={5} className="text-center text-muted">
                No scopes defined
              </td>
            </tr>
          )}
        </tbody>
      </Table>

      {/* Create Scope Modal */}
      <Modal show={showCreate} onHide={() => setShowCreate(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title>Add Scope</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          <Form.Group className="mb-3">
            <Form.Label>Name</Form.Label>
            <Form.Control
              type="text"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="e.g. read, write, admin"
            />
          </Form.Group>
          <Form.Group className="mb-3">
            <Form.Label>Audience</Form.Label>
            <Form.Control
              type="text"
              value={newAudience}
              onChange={(e) => setNewAudience(e.target.value)}
              placeholder="e.g. https://api.example.com"
            />
          </Form.Group>
          <Form.Group className="mb-3">
            <Form.Label>Description</Form.Label>
            <Form.Control
              as="textarea"
              rows={2}
              value={newDescription}
              onChange={(e) => setNewDescription(e.target.value)}
            />
          </Form.Group>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={() => setShowCreate(false)}>
            Cancel
          </Button>
          <Button variant="primary" onClick={handleCreate} disabled={!newName || !newAudience}>
            Create
          </Button>
        </Modal.Footer>
      </Modal>

      {/* Edit Scope Modal */}
      <Modal show={!!editScope} onHide={() => setEditScope(null)} centered>
        <Modal.Header closeButton>
          <Modal.Title>Edit Scope: {editScope?.name}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          <Form.Group className="mb-3">
            <Form.Label>Audience</Form.Label>
            <Form.Control
              type="text"
              value={editAudience}
              onChange={(e) => setEditAudience(e.target.value)}
            />
          </Form.Group>
          <Form.Group className="mb-3">
            <Form.Label>Description</Form.Label>
            <Form.Control
              as="textarea"
              rows={2}
              value={editDescription}
              onChange={(e) => setEditDescription(e.target.value)}
            />
          </Form.Group>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={() => setEditScope(null)}>
            Cancel
          </Button>
          <Button variant="primary" onClick={handleUpdate} disabled={!editAudience}>
            Save
          </Button>
        </Modal.Footer>
      </Modal>

      <ConfirmDialog
        show={!!deleteName}
        title="Delete Scope"
        message={`Are you sure you want to delete the scope "${deleteName}"? This cannot be undone.`}
        onConfirm={() => {
          if (deleteName) handleDelete(deleteName);
          setDeleteName(null);
        }}
        onCancel={() => setDeleteName(null)}
        confirmLabel="Delete"
      />
    </>
  );
}
