import { AxiosInstance } from 'axios';
import { Setting, SettingUpdateRequest } from '../types';

export const settingsApi = {
  list: (api: AxiosInstance) =>
    api.get<Setting[]>('/api/admin/settings').then((r) => r.data),

  update: (api: AxiosInstance, key: string, data: SettingUpdateRequest) =>
    api.put<Setting>(`/api/admin/settings/${encodeURIComponent(key)}`, data).then((r) => r.data),
};
