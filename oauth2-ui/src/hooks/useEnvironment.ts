import { useQuery } from '@tanstack/react-query';
import axios from 'axios';

interface UiConfig {
  environment: string | null;
  publicUrl: string | null;
}

async function fetchConfig(): Promise<UiConfig> {
  const { data } = await axios.get<UiConfig>('/api/ui/config');
  return data;
}

export function useEnvironment(): string | null {
  const { data } = useQuery({
    queryKey: ['ui-config'],
    queryFn: fetchConfig,
    staleTime: Infinity,
  });
  return data?.environment ?? null;
}

export function usePublicUrl(): string | null {
  const { data } = useQuery({
    queryKey: ['ui-config'],
    queryFn: fetchConfig,
    staleTime: Infinity,
  });
  return data?.publicUrl ?? null;
}
