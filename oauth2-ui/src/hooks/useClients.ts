import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useApiClient } from './useApiClient';
import { clientsApi } from '../api/clientsApi';
import { ClientCreateRequest, ClientUpdateRequest } from '../types';

export function useClients() {
  const api = useApiClient();

  return useQuery({
    queryKey: ['clients'],
    queryFn: () => clientsApi.list(api),
  });
}

export function useClient(id: string) {
  const api = useApiClient();

  return useQuery({
    queryKey: ['clients', id],
    queryFn: () => clientsApi.get(api, id),
    enabled: !!id,
  });
}

export function useCreateClient() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (data: ClientCreateRequest) => clientsApi.create(api, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['clients'] });
    },
  });
}

export function useUpdateClient() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: ClientUpdateRequest }) =>
      clientsApi.update(api, id, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['clients'] });
    },
  });
}

export function useDeleteClient() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (id: string) => clientsApi.delete(api, id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['clients'] });
    },
  });
}
