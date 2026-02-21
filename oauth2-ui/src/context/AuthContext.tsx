import { createContext, useContext, useState, useCallback, ReactNode } from 'react';

interface AuthContextType {
  token: string | null;
  displayName: string | null;
  login: (token: string, displayName: string) => void;
  logout: () => void;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | null>(null);

const TOKEN_KEY = 'auth_token';
const DISPLAY_NAME_KEY = 'auth_display_name';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(
    () => sessionStorage.getItem(TOKEN_KEY)
  );
  const [displayName, setDisplayName] = useState<string | null>(
    () => sessionStorage.getItem(DISPLAY_NAME_KEY)
  );

  const login = useCallback((newToken: string, newDisplayName: string) => {
    sessionStorage.setItem(TOKEN_KEY, newToken);
    sessionStorage.setItem(DISPLAY_NAME_KEY, newDisplayName);
    setToken(newToken);
    setDisplayName(newDisplayName);
  }, []);

  const logout = useCallback(() => {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(DISPLAY_NAME_KEY);
    setToken(null);
    setDisplayName(null);
  }, []);

  return (
    <AuthContext.Provider value={{ token, displayName, login, logout, isAuthenticated: !!token }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
