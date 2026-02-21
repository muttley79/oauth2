import { Card, Row, Col, Badge } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { useClients } from '../hooks/useClients';
import { useSigningKeys } from '../hooks/useSigningKeys';
import { useEnvironment } from '../hooks/useEnvironment';

export function DashboardPage() {
  const environment = useEnvironment();
  const { data: clients } = useClients();
  const { data: keys } = useSigningKeys();
  const activeKey = keys?.find((k) => k.active);

  return (
    <>
      <h2 className="page-title mb-4">
        Dashboard
        {environment && (
          <Badge bg="secondary" className="ms-2 align-middle fs-6 fw-normal">
            {environment}
          </Badge>
        )}
      </h2>
      <Row>
        <Col md={4}>
          <Card className="mb-3 card-hover-lift">
            <Card.Body>
              <div className="d-flex align-items-center mb-2">
                <svg className="dashboard-icon me-2 text-primary" xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <rect x="2" y="7" width="20" height="14" rx="2" ry="2"/><path d="M16 7V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v3"/>
                </svg>
                <Card.Title className="mb-0">OAuth Clients</Card.Title>
              </div>
              <p className="display-6">{clients?.length ?? '-'}</p>
              <Link to="/clients">Manage clients</Link>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="mb-3 card-hover-lift">
            <Card.Body>
              <div className="d-flex align-items-center mb-2">
                <svg className="dashboard-icon me-2 text-success" xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"/>
                </svg>
                <Card.Title className="mb-0">Signing Keys</Card.Title>
              </div>
              <p className="display-6">{keys?.length ?? '-'}</p>
              <Link to="/signing-keys">Manage keys</Link>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="mb-3 card-hover-lift">
            <Card.Body>
              <div className="d-flex align-items-center mb-2">
                <svg className="dashboard-icon me-2 text-warning" xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
                </svg>
                <Card.Title className="mb-0">Active Key</Card.Title>
              </div>
              <p className="display-6">{activeKey?.kid ?? 'None'}</p>
              <Link to="/signing-keys">View keys</Link>
            </Card.Body>
          </Card>
        </Col>
      </Row>
    </>
  );
}
