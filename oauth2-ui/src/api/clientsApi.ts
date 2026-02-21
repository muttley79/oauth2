import { AxiosInstance } from 'axios';
import { OAuthClient, ClientCreateRequest, ClientUpdateRequest } from '../types';

export const clientsApi = {
  list: (api: AxiosInstance) =>
    api.get<OAuthClient[]>('/api/admin/clients').then((r) => r.data),

  get: (api: AxiosInstance, id: string) =>
    api.get<OAuthClient>(`/api/admin/clients/${id}`).then((r) => r.data),

  create: (api: AxiosInstance, data: ClientCreateRequest) =>
    api.post<OAuthClient>('/api/admin/clients', data).then((r) => r.data),

  update: (api: AxiosInstance, id: string, data: ClientUpdateRequest) =>
    api.put<OAuthClient>(`/api/admin/clients/${id}`, data).then((r) => r.data),

  delete: (api: AxiosInstance, id: string) =>
    api.delete(`/api/admin/clients/${id}`),
};
