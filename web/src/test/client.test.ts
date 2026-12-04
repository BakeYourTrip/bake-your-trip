import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { ApiError, api, queryString, setTokenProvider } from '../api/client';
import { canRetry, errorMessage } from '../lib/errors';
import { server } from './server';

describe('api client', () => {
  it('sends the bearer token it is given', async () => {
    let auth: string | null = null;
    setTokenProvider(async () => 'abc.def');
    server.use(
      http.get('/api/v2/ping', ({ request }) => {
        auth = request.headers.get('Authorization');
        return HttpResponse.json({ ok: true });
      }),
    );
    expect(await api.get('/api/v2/ping')).toEqual({ ok: true });
    expect(auth).toBe('Bearer abc.def');
  });

  it('sends no Authorization header when signed out', async () => {
    let auth: string | null = 'unset';
    server.use(
      http.get('/api/v2/ping', ({ request }) => {
        auth = request.headers.get('Authorization');
        return HttpResponse.json({});
      }),
    );
    await api.get('/api/v2/ping');
    expect(auth).toBeNull();
  });

  it('reads an RFC 9457 problem document', async () => {
    server.use(
      http.get('/api/v2/bookings/X', () =>
        HttpResponse.json(
          { type: 'about:blank', title: 'Not Found', status: 404, detail: 'No booking X', code: 'BK-404' },
          { status: 404, headers: { 'Content-Type': 'application/problem+json' } },
        ),
      ),
    );
    const error = await api.get('/api/v2/bookings/X').catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    const api404 = error as ApiError;
    expect(api404.status).toBe(404);
    expect(api404.title).toBe('Not Found');
    expect(api404.detail).toBe('No booking X');
    expect(api404.code).toBe('BK-404');
    expect(errorMessage(api404)).toBe('No booking X');
    expect(canRetry(api404)).toBe(false);
  });

  it('copes with an error page that is not JSON', async () => {
    server.use(http.get('/api/v2/slow', () => new HttpResponse('<html>maintenance</html>', { status: 503, headers: { 'Content-Type': 'text/html' } })));
    const error = (await api.get('/api/v2/slow').catch((e: unknown) => e)) as ApiError;
    expect(error.status).toBe(503);
    expect(canRetry(error)).toBe(true);
    expect(errorMessage(error)).toBeTruthy();
  });

  it('reports a network failure with status 0', async () => {
    server.use(http.get('/api/v2/down', () => HttpResponse.error()));
    const error = (await api.get('/api/v2/down').catch((e: unknown) => e)) as ApiError;
    expect(error.status).toBe(0);
    expect(errorMessage(error)).toMatch(/could not be reached/);
    expect(canRetry(error)).toBe(true);
  });

  it('posts and puts JSON bodies', async () => {
    const bodies: unknown[] = [];
    server.use(
      http.post('/api/v2/things', async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ id: 1 });
      }),
      http.put('/api/v2/things/1', async ({ request }) => {
        bodies.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    expect(await api.post('/api/v2/things', { a: 1 })).toEqual({ id: 1 });
    expect(await api.put('/api/v2/things/1', { value: 'x' })).toBeUndefined();
    expect(bodies).toEqual([{ a: 1 }, { value: 'x' }]);
  });

  it('builds a query string without empty values', () => {
    expect(queryString({ a: 'x', b: '', c: undefined, d: null, e: 0, f: 'y z' })).toBe('?a=x&e=0&f=y+z');
    expect(queryString({})).toBe('');
  });
});
