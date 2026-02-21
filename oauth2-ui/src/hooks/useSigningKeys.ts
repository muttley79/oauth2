import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useApiClient } from './useApiClient';
import { signingKeysApi } from '../api/signingKeysApi';
import { SigningKeyImportRequest } from '../types';

export function useSigningKeys() {
  const api = useApiClient();

  return useQuery({
    queryKey: ['signing-keys'],
    queryFn: () => signingKeysApi.list(api),
  });
}

export function useGenerateKey() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: ({ kid, activate }: { kid: string; activate: boolean }) =>
      signingKeysApi.generate(api, kid, activate),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['signing-keys'] });
    },
  });
}

export function useImportKey() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (data: SigningKeyImportRequest) => signingKeysApi.import(api, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['signing-keys'] });
    },
  });
}

export function useActivateKey() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (kid: string) => signingKeysApi.activate(api, kid),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['signing-keys'] });
    },
  });
}

export function useDeleteKey() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: (kid: string) => signingKeysApi.delete(api, kid),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['signing-keys'] });
    },
  });
}
