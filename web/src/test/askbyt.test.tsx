import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { booking, page, trip } from './fixtures';
import { renderApp } from './render';
import { server } from './server';

type AskBody = { question?: string; sessionId?: string; pnr?: string };

async function ask(text: string) {
  await userEvent.click(await screen.findByRole('button', { name: 'Ask BYT' }));
  await userEvent.type(screen.getByLabelText('Message to Ask BYT'), text);
  await userEvent.click(screen.getByRole('button', { name: 'Send' }));
}

describe('Ask BYT widget', () => {
  it('sends the question with a session id and shows the answer', async () => {
    let body: AskBody = {};
    let auth: string | null = null;
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.post('/api/v1/askbyt', async ({ request }) => {
        body = (await request.json()) as AskBody;
        auth = request.headers.get('Authorization');
        return HttpResponse.json({ answer: 'Refunds reach you in 5 to 7 working days.', source: 'legacy', matchedId: 12 });
      }),
    );
    renderApp('/trips', { roles: ['traveller'] });
    await ask('How long does a refund take?');

    expect(await screen.findByText('Refunds reach you in 5 to 7 working days.')).toBeInTheDocument();
    expect(screen.getByText('From our help centre')).toBeInTheDocument();
    expect(body.question).toBe('How long does a refund take?');
    expect(body.sessionId).toMatch(/^[0-9a-f-]{36}$/);
    expect(body.pnr).toBeUndefined();
    expect(auth).toBe('Bearer test-token');
    expect(sessionStorage.getItem('byt.ask.session')).toBe(body.sessionId);
  });

  it('notes a fallback answer quietly', async () => {
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.post('/api/v1/askbyt', () => HttpResponse.json({ answer: "Sorry, I can't help with that. Please contact BYT care.", source: 'fallback', matchedId: null })),
    );
    renderApp('/trips', { roles: ['traveller'] });
    await ask('Something odd');
    expect(await screen.findByText(/Please contact BYT care/)).toBeInTheDocument();
    expect(screen.getByText('Standard answer from our help centre')).toBeInTheDocument();
  });

  it('tells the assistant which booking is on screen', async () => {
    let body: AskBody = {};
    server.use(
      http.get('/api/v2/bookings/K7Q2ZP', () => HttpResponse.json(booking())),
      http.get('/api/v2/trips/K7Q2ZP', () => HttpResponse.json(trip())),
      http.post('/api/v1/askbyt', async ({ request }) => {
        body = (await request.json()) as AskBody;
        return HttpResponse.json({ answer: 'Your flight is delayed by 45 minutes.', source: 'desk', matchedId: null });
      }),
    );
    renderApp('/trips/K7Q2ZP', { roles: ['traveller'] });
    await ask('Is my flight on time?');
    expect(await screen.findByText('Your flight is delayed by 45 minutes.')).toBeInTheDocument();
    expect(body.pnr).toBe('K7Q2ZP');
  });

  it('sends a quick reply as a question', async () => {
    let body: AskBody = {};
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.post('/api/v1/askbyt', async ({ request }) => {
        body = (await request.json()) as AskBody;
        return HttpResponse.json({ answer: 'Cabin bags up to 7 kg are free.', source: 'legacy', matchedId: 3 });
      }),
    );
    renderApp('/trips', { roles: ['traveller'] });
    await userEvent.click(await screen.findByRole('button', { name: 'Ask BYT' }));
    await userEvent.click(screen.getByRole('button', { name: 'Baggage allowance' }));
    expect(await screen.findByText('Cabin bags up to 7 kg are free.')).toBeInTheDocument();
    expect(body.question).toBe('Baggage allowance');
  });

  it('says so when the assistant cannot answer', async () => {
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.post('/api/v1/askbyt', () => HttpResponse.json({ title: 'Error', status: 500 }, { status: 500 })),
    );
    renderApp('/trips', { roles: ['traveller'] });
    await ask('Hello');
    expect(await screen.findByText('Ask BYT could not answer. Send your message again.')).toBeInTheDocument();
  });
});
