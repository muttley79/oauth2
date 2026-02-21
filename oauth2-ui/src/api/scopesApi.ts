import { AxiosInstance } from 'axios';
import { ScopeDefinition, ScopeCreateRequest, ScopeUpdateRequest } from '../types';

export const scopesApi = {
  list: (api: AxiosInstance) =>
    api.get<ScopeDefinition[]>('/api/admin/scopes').then((r) => r.data),

  get: (api: AxiosInstance, name: string) =>
    api.get<ScopeDefinition>(`/api/admin/scopes/${encodeURIComponent(name)}`).then((r) => r.data),

  create: (api: AxiosInstance, data: ScopeCreateRequest) =>
    api.post<ScopeDefinition>('/api/admin/scopes', data).then((r) => r.data),

  update: (api: AxiosInstance, name: string, data: ScopeUpdateRequest) =>
    api.put<ScopeDefinition>(`/api/admin/scopes/${encodeURIComponent(name)}`, data).then((r) => r.data),

  delete: (api: AxiosInstance, name: string) =>
    api.delete(`/api/admin/scopes/${encodeURIComponent(name)}`),
};
