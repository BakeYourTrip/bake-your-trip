import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { setTokenProvider } from '../api/client';
import type { AuthClient } from './client';
import { hasAny, type Identity } from './roles';

type Phase = 'starting' | 'signed-out' | 'signed-in' | 'failed';

interface AuthState {
  phase: Phase;
  identity: Identity | null;
  login: () => void;
  logout: () => void;
  hasRole: (...roles: string[]) => boolean;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ client, children }: { client: AuthClient; children: ReactNode }) {
  const [phase, setPhase] = useState<Phase>('starting');
  const [identity, setIdentity] = useState<Identity | null>(null);
  const started = useRef(false);

  useEffect(() => {
    setTokenProvider(() => client.token());
  }, [client]);

  useEffect(() => {
    // init() must run once per page load; StrictMode mounts effects twice in development.
    if (started.current) return;
    started.current = true;
    client
      .init()
      .then((authenticated) => {
        setIdentity(authenticated ? client.identity() : null);
        setPhase(authenticated ? 'signed-in' : 'signed-out');
      })
      .catch(() => setPhase('failed'));
  }, [client]);

  const login = useCallback(() => void client.login(), [client]);
  const logout = useCallback(() => void client.logout(), [client]);

  const value = useMemo<AuthState>(
    () => ({
      phase,
      identity,
      login,
      logout,
      hasRole: (...roles: string[]) => hasAny(identity, roles),
    }),
    [phase, identity, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
