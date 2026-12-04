import type { ReactElement } from 'react';
import { render } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { vi } from 'vitest';
import App from '../App';
import { AuthProvider } from '../auth/AuthContext';
import type { AuthClient } from '../auth/client';
import type { Identity } from '../auth/roles';

export interface TestUser {
  roles: string[];
  corpCd?: string | null;
  name?: string;
}

/** A stand-in for the Keycloak adapter: signed in as the given user, or signed out when `user` is null. */
export function fakeAuth(user: TestUser | null) {
  const identity: Identity | null = user
    ? { username: 'test.user', name: user.name ?? 'Asha Sharma', email: 'asha@example.com', roles: user.roles, corpCd: user.corpCd ?? null }
    : null;
  const client = {
    init: vi.fn(async () => identity !== null),
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    token: vi.fn(async () => (identity ? 'test-token' : undefined)),
    identity: () => identity,
  } satisfies AuthClient;
  return client;
}

function providers(ui: ReactElement, client: AuthClient, route: string) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider client={client}>
        <MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

/** Renders the whole app at a route, signed in as `user` (or signed out). */
export function renderApp(route: string, user: TestUser | null) {
  const client = fakeAuth(user);
  render(providers(<App />, client, route));
  return client;
}
