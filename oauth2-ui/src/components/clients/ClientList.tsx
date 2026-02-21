import { useState } from 'react';
import { Table, Badge, Button } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { useClients, useDeleteClient } from '../../hooks/useClients';
import { LoadingSpinner } from '../common/LoadingSpinner';
import { ErrorAlert } from '../common/ErrorAlert';
import { ConfirmDialog } from '../common/ConfirmDialog';

export function ClientList() {
  const { data: clients, isLoading, error } = useClients();
  const deleteClient = useDeleteClient();
  const [deleteId, setDeleteId] = useState<string | null>(null);

  if (isLoading) return <LoadingSpinner />;
  if (error) return <ErrorAlert message="Failed to load clients" />;

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="page-title mb-0">OAuth Clients</h2>
        <Link to="/clients/new" className="btn btn-primary">
          Add Client
        </Link>
      </div>

      <Table striped hover responsive className="table-styled" style={{ tableLayout: 'fixed' }}>
        <colgroup>
          <col style={{ width: '18%' }} />
          <col style={{ width: '13%' }} />
          <col />
          <col style={{ width: '90px' }} />
          <col style={{ width: '140px' }} />
          <col style={{ width: '140px' }} />
        </colgroup>
        <thead>
          <tr>
            <th>Client ID</th>
            <th>Name</th>
            <th>Scopes</th>
            <th>Status</th>
            <th>Created By</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {clients?.map((client) => (
            <tr key={client.id}>
              <td>
                <Link to={`/clients/${client.id}`}>{client.clientId}</Link>
              </td>
              <td>{client.clientName}</td>
              <td>
                {client.scopes ? (
                  <div className="d-flex flex-wrap gap-1">
                    {client.scopes.split(/\s+/).filter(Boolean).map((scope) => (
                      <span key={scope} className="scope-chip">{scope}</span>
                    ))}
                  </div>
                ) : (
                  <span className="text-muted">-</span>
                )}
              </td>
              <td>
                <Badge bg={client.enabled ? 'success' : 'secondary'}>
                  {client.enabled ? 'Enabled' : 'Disabled'}
                </Badge>
              </td>
              <td>{client.createdBy ?? <span className="text-muted">-</span>}</td>
              <td>
                <Link
                  to={`/clients/${client.id}`}
                  className="btn btn-outline-primary btn-sm me-2"
                >
                  Edit
                </Link>
                <Button
                  size="sm"
                  variant="outline-danger"
                  onClick={() => setDeleteId(client.id)}
                >
                  Delete
                </Button>
              </td>
            </tr>
          ))}
          {clients?.length === 0 && (
            <tr>
              <td colSpan={6} className="text-center text-muted">
                No clients configured
              </td>
            </tr>
          )}
        </tbody>
      </Table>

      <ConfirmDialog
        show={!!deleteId}
        title="Delete Client"
        message="Are you sure you want to delete this client? This action cannot be undone."
        onConfirm={() => {
          if (deleteId) deleteClient.mutate(deleteId);
          setDeleteId(null);
        }}
        onCancel={() => setDeleteId(null)}
        confirmLabel="Delete"
      />
    </>
  );
}
