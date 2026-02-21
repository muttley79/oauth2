import { Container } from 'react-bootstrap';
import { Outlet } from 'react-router-dom';
import { Header } from './Header';

export function AppLayout() {
  return (
    <>
      <Header />
      <div className="content-area">
        <Container fluid className="px-4 py-3">
          <Outlet />
        </Container>
      </div>
      <footer className="app-footer">
        CAL OAuth Manager. 2026 by Applicative Infrastructure Team
      </footer>
    </>
  );
}
