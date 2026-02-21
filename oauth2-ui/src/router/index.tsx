import { createBrowserRouter } from 'react-router-dom';
import { AppLayout } from '../components/layout/AppLayout';
import { ProtectedRoute } from '../components/common/ProtectedRoute';
import { LoginPage } from '../pages/LoginPage';
import { DashboardPage } from '../pages/DashboardPage';
import { ClientsPage } from '../pages/ClientsPage';
import { ClientDetailPage } from '../pages/ClientDetailPage';
import { SigningKeysPage } from '../pages/SigningKeysPage';
import { ScopesPage } from '../pages/ScopesPage';
import { SettingsPage } from '../pages/SettingsPage';
import { WikiPage } from '../pages/WikiPage';

export const router = createBrowserRouter([
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    element: <AppLayout />,
    children: [
      {
        path: '/',
        element: (
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/clients',
        element: (
          <ProtectedRoute>
            <ClientsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/clients/new',
        element: (
          <ProtectedRoute>
            <ClientDetailPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/clients/:id',
        element: (
          <ProtectedRoute>
            <ClientDetailPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/signing-keys',
        element: (
          <ProtectedRoute>
            <SigningKeysPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/scopes',
        element: (
          <ProtectedRoute>
            <ScopesPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/settings',
        element: (
          <ProtectedRoute>
            <SettingsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '/wiki',
        element: (
          <ProtectedRoute>
            <WikiPage />
          </ProtectedRoute>
        ),
      },
    ],
  },
]);
