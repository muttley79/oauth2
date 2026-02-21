import axios from 'axios';

export function extractApiError(err: unknown, fallback = 'An unexpected error occurred'): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data;
    if (data) {
      if (data.fields && typeof data.fields === 'object') {
        return Object.entries(data.fields as Record<string, string>)
          .map(([field, message]) => `${field}: ${message}`)
          .join(', ');
      }
      if (typeof data.message === 'string') return data.message;
      if (typeof data.error_description === 'string') return data.error_description;
    }
  }
  if (err instanceof Error) return err.message;
  return fallback;
}
