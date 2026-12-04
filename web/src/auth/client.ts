import Keycloak from 'keycloak-js';
import { runtimeConfig } from '../config';
import type { Identity } from './roles';

/** What the app needs from the identity provider. The Keycloak adapter below is the only implementation. */
export interface AuthClient {
  /** Resolves true when the browser holds a session, false when it does not. */
  init(): Promise<boolean>;
  login(): Promise<void>;
  logout(): Promise<void>;
  /** A token valid for at least the next half minute, refreshed when needed. Undefined when signed out. */
  token(): Promise<string | undefined>;
  identity(): Identity | null;
}

interface TokenClaims {
  preferred_username?: string;
  name?: string;
  email?: string;
  corp_cd?: string;
  realm_access?: { roles?: string[] };
}

export function createKeycloakClient(): AuthClient {
  const cfg = runtimeConfig();
  const kc = new Keycloak({ url: cfg.keycloakUrl, realm: cfg.realm, clientId: cfg.clientId });

  return {
    init: () =>
      kc.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      }),
    login: () => kc.login({ redirectUri: window.location.href }),
    logout: () => kc.logout({ redirectUri: window.location.origin }),
    async token() {
      if (!kc.authenticated) return undefined;
      try {
        await kc.updateToken(30);
      } catch {
        await kc.login({ redirectUri: window.location.href });
        return undefined;
      }
      return kc.token;
    },
    identity() {
      const claims = kc.tokenParsed as TokenClaims | undefined;
      if (!kc.authenticated || !claims) return null;
      return {
        username: claims.preferred_username ?? '',
        name: claims.name ?? claims.preferred_username ?? '',
        email: claims.email ?? '',
        roles: claims.realm_access?.roles ?? [],
        corpCd: claims.corp_cd ?? null,
      };
    },
  };
}
