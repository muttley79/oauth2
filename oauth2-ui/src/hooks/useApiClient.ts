import { useMemo } from 'react';
import { useAuth } from '../context/AuthContext';
import { getApiClient } from '../api/apiClient';

export function useApiClient() {
  const { logout } = useAuth();

  return useMemo(
    () => getApiClient(logout),
    [logout]
  );
}
