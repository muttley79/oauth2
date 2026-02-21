import { AxiosInstance } from 'axios';
import { SigningKey, SigningKeyImportRequest, ReloadResponse } from '../types';

export const signingKeysApi = {
  list: (api: AxiosInstance) =>
    api.get<SigningKey[]>('/api/admin/signing-keys').then((r) => r.data),

  generate: (api: AxiosInstance, kid: string, activate: boolean) =>
    api
      .post<SigningKey>(
        `/api/admin/signing-keys/generate?kid=${encodeURIComponent(kid)}&activate=${activate}`
      )
      .then((r) => r.data),

  import: (api: AxiosInstance, data: SigningKeyImportRequest) =>
    api.post<SigningKey>('/api/admin/signing-keys/import', data).then((r) => r.data),

  activate: (api: AxiosInstance, kid: string) =>
    api.post<SigningKey>(`/api/admin/signing-keys/${encodeURIComponent(kid)}/activate`).then((r) => r.data),

  delete: (api: AxiosInstance, kid: string) =>
    api.delete(`/api/admin/signing-keys/${encodeURIComponent(kid)}`),

  reload: (api: AxiosInstance) =>
    api.post<ReloadResponse>('/api/admin/reload').then((r) => r.data),
};
