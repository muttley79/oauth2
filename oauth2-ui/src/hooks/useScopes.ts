import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useApiClient } from './useApiClient';
import { scopesApi } from '../api/scopesApi';
import { ScopeCreateRequest, ScopeUpdateRequest } from '../types';

export function useScopes() {
  const api = useApiClient();

  return useQuery({
    queryKey: ['scopes'],
    queryFn: () => scopesApi.list(api),
  });
}

export function useCreateScope() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (data: ScopeCreateRequest) => scopesApi.create(api, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['scopes'] });
    },
  });
}

export function useUpdateScope() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: ({ name, data }: { name: string; data: ScopeUpdateRequest }) =>
      scopesApi.update(api, name, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['scopes'] });
    },
  });
}

export function useDeleteScope() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (name: string) => scopesApi.delete(api, name),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['scopes'] });
    },
  });
}
