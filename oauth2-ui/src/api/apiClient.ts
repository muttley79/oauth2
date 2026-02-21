import axios, { AxiosInstance } from 'axios';

let instance: AxiosInstance | null = null;

export function getApiClient(onUnauthorized: () => void): AxiosInstance {
  if (!instance) {
    instance = axios.create({
      baseURL: '/proxy',
      headers: { 'Content-Type': 'application/json' },
    });

    instance.interceptors.request.use((config) => {
      const token = sessionStorage.getItem('auth_token');
      if (token) {
        config.headers.Authorization = `Bearer ${token}`;
      }
      return config;
    });

    instance.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401) {
          sessionStorage.removeItem('auth_token');
          onUnauthorized();
        }
        return Promise.reject(error);
      }
    );
  }

  return instance;
}
