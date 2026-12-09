import { createContext, useContext, useEffect, useState, useCallback, type ReactNode } from 'react';
import { get, post, setToken, getToken } from '../lib/api';
import type { AuthResponse, UserDto } from '../lib/types';

interface AuthContextValue {
  user: UserDto | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  refreshMe: () => Promise<void>;
  hasRole: (...roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserDto | null>(null);
  const [loading, setLoading] = useState(true);

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
  }, []);

  const refreshMe = useCallback(async () => {
    const me = await get<UserDto>('/users/me');
    setUser(me);
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    const res = await post<AuthResponse>('/auth/login', { username, password });
    setToken(res.accessToken);
    setUser(res.user);
    try {
      await refreshMe();
    } catch {
      /* keep login response user */
    }
  }, [refreshMe]);

  useEffect(() => {
    const handler = () => logout();
    window.addEventListener('biofab:unauthorized', handler);
    if (getToken()) {
      refreshMe()
        .catch(() => logout())
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
    return () => window.removeEventListener('biofab:unauthorized', handler);
  }, [logout, refreshMe]);

  const hasRole = useCallback(
    (...roles: string[]) => {
      if (!user) return false;
      const normalized = user.roles.map((r) => r.replace(/^ROLE_/, ''));
      return roles.some((r) => normalized.includes(r.replace(/^ROLE_/, '')));
    },
    [user]
  );

  return (
    <AuthContext.Provider value={{ user, loading, login, logout, refreshMe, hasRole }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
