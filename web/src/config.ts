export interface RuntimeConfig {
  keycloakUrl: string;
  realm: string;
  clientId: string;
}

declare global {
  interface Window {
    __BYT_CONFIG__?: Partial<RuntimeConfig>;
  }
}

const DEFAULTS: RuntimeConfig = {
  keycloakUrl: 'http://localhost:8180',
  realm: 'byt',
  clientId: 'byt-web',
};

/** Values come from /config.js, which the web container writes at start-up from its environment. */
export function runtimeConfig(): RuntimeConfig {
  return { ...DEFAULTS, ...(typeof window === 'undefined' ? {} : window.__BYT_CONFIG__) };
}
