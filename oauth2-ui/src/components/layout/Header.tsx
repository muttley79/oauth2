import { Navbar, Container, Nav, Button } from 'react-bootstrap';
import { Link, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export function Header() {
  const { isAuthenticated, displayName, logout } = useAuth();
  const { pathname } = useLocation();

  return (
    <Navbar bg="dark" variant="dark" expand="lg">
      <Container fluid>
        <Navbar.Brand as={Link} to="/" className="d-flex align-items-center gap-2">
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          </svg>
          OAuth2 Admin
        </Navbar.Brand>
        <Navbar.Toggle />
        <Navbar.Collapse>
          {isAuthenticated && (
            <Nav className="me-auto">
              <Nav.Link
                as={Link}
                to="/clients"
                className={pathname.startsWith('/clients') ? 'active' : ''}
              >
                Clients
              </Nav.Link>
              <Nav.Link
                as={Link}
                to="/signing-keys"
                className={pathname.startsWith('/signing-keys') ? 'active' : ''}
              >
                Signing Keys
              </Nav.Link>
              <Nav.Link
                as={Link}
                to="/scopes"
                className={pathname.startsWith('/scopes') ? 'active' : ''}
              >
                Scopes
              </Nav.Link>
              <Nav.Link
                as={Link}
                to="/settings"
                className={pathname.startsWith('/settings') ? 'active' : ''}
              >
                Settings
              </Nav.Link>
              <Nav.Link
                as={Link}
                to="/wiki"
                className={pathname.startsWith('/wiki') ? 'active' : ''}
              >
                Wiki
              </Nav.Link>
            </Nav>
          )}
          <Nav className="ms-auto align-items-center">
            {isAuthenticated && (
              <>
                {displayName && (
                  <Navbar.Text className="me-2">{displayName}</Navbar.Text>
                )}
                <Button variant="outline-light" size="sm" onClick={logout}>
                  Logout
                </Button>
              </>
            )}
          </Nav>
        </Navbar.Collapse>
      </Container>
    </Navbar>
  );
}
