import axios from 'axios';
import { AdminLoginRequest, AdminLoginResponse } from '../types';

export async function loginApi(
  credentials: AdminLoginRequest
): Promise<AdminLoginResponse> {
  const { data } = await axios.post<AdminLoginResponse>(
    '/proxy/api/admin/auth/login',
    credentials
  );
  return data;
}
