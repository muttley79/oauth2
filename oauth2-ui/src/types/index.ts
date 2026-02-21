export interface OAuthClient {
  id: string;
  clientId: string;
  clientName: string;
  certFingerprintSha256: string;
  certPem: string | null;
  scopes: string | null;
  enabled: boolean;
  tokenTtlSeconds: number | null;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ClientCreateRequest {
  clientId: string;
  clientName: string;
  certFingerprintSha256: string;
  certPem?: string;
  scopes?: string;
  enabled?: boolean;
  tokenTtlSeconds?: number;
}

export interface ClientUpdateRequest {
  clientName?: string;
  certFingerprintSha256?: string;
  certPem?: string;
  scopes?: string;
  enabled?: boolean;
  tokenTtlSeconds?: number;
}

export interface SigningKey {
  id: string;
  kid: string;
  algorithm: string;
  publicKeyPem: string;
  active: boolean;
  createdBy: string | null;
  createdAt: string;
  expiresAt: string | null;
}

export interface SigningKeyImportRequest {
  kid: string;
  publicKeyPem: string;
  privateKeyPem: string;
  active?: boolean;
}

export interface Setting {
  key: string;
  value: string;
  description: string | null;
  updatedAt: string;
}

export interface SettingUpdateRequest {
  value: string;
  description?: string;
}

export interface ScopeDefinition {
  name: string;
  audience: string;
  description: string | null;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ScopeCreateRequest {
  name: string;
  audience: string;
  description?: string;
}

export interface ScopeUpdateRequest {
  audience?: string;
  description?: string;
}

export interface AdminLoginRequest {
  username: string;
  password: string;
}

export interface AdminLoginResponse {
  token: string;
  expiresIn: number;
  displayName: string;
}

export interface ReloadResponse {
  status: string;
  clientsLoaded: number;
  keysLoaded: number;
  settingsLoaded: number;
}
