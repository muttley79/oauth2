import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useApiClient } from './useApiClient';
import { settingsApi } from '../api/settingsApi';
import { SettingUpdateRequest } from '../types';

export function useSettings() {
  const api = useApiClient();

  return useQuery({
    queryKey: ['settings'],
    queryFn: () => settingsApi.list(api),
  });
}

export function useUpdateSetting() {
  const api = useApiClient();
  const qc = useQueryClient();

  return useMutation({
    mutationFn: ({ key, data }: { key: string; data: SettingUpdateRequest }) =>
      settingsApi.update(api, key, data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['settings'] }),
  });
}
