import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { booking, page, trip } from './fixtures';
import { renderApp } from './render';
import { server } from './server';

describe('Company bookings', () => {
  it('asks for the bookings of the company in the token', async () => {
    const seen: URL[] = [];
    server.use(
      http.get('/api/v2/bookings', ({ request }) => {
        seen.push(new URL(request.url));
        return HttpResponse.json({ items: [booking()], page: 0, size: 20, total: 41 });
      }),
    );
    renderApp('/company', { roles: ['travel_admin'], corpCd: 'MRDN' });

    const link = await screen.findByRole('link', { name: 'K7Q2ZP' });
    expect(link).toHaveAttribute('href', '/trips/K7Q2ZP');
    expect(seen[0].searchParams.get('corpCd')).toBe('MRDN');
    expect(screen.getByText('1–20 of 41')).toBeInTheDocument();
    expect(screen.getByText('Page 1 of 3')).toBeInTheDocument();
  });

  it('applies the status and date filters and goes back to the first page', async () => {
    const seen: URL[] = [];
    server.use(
      http.get('/api/v2/bookings', ({ request }) => {
        seen.push(new URL(request.url));
        return HttpResponse.json({ items: [booking()], page: Number(new URL(request.url).searchParams.get('page')), size: 20, total: 60 });
      }),
    );
    renderApp('/company', { roles: ['travel_admin'], corpCd: 'MRDN' });
    await userEvent.click(await screen.findByRole('button', { name: /Next/ }));
    await waitFor(() => expect(seen[seen.length - 1]?.searchParams.get('page')).toBe('1'));

    await userEvent.selectOptions(screen.getByLabelText('Status'), 'XX');
    await userEvent.type(screen.getByLabelText('Booked from'), '2026-11-01');
    await userEvent.click(screen.getByRole('button', { name: 'Apply filters' }));

    await waitFor(() => {
      const last = seen[seen.length - 1]!;
      expect(last.searchParams.get('status')).toBe('XX');
      expect(last.searchParams.get('fromDate')).toBe('2026-11-01');
      expect(last.searchParams.get('corpCd')).toBe('MRDN');
      expect(last.searchParams.get('page')).toBe('0');
    });
  });

  it('explains when the account has no company', async () => {
    renderApp('/company', { roles: ['travel_admin'] });
    expect(await screen.findByText('No company on your account')).toBeInTheDocument();
  });

  it('shows the traveller on a booking opened from the company list', async () => {
    server.use(
      http.get('/api/v2/bookings/K7Q2ZP', () => HttpResponse.json(booking())),
      http.get('/api/v2/trips/K7Q2ZP', () => HttpResponse.json(trip())),
      http.get('/api/v2/travellers/100231', () =>
        HttpResponse.json({ paxId: 100231, firstName: 'Priya', lastName: 'Nair', email: 'priya.nair@meridianbank.example', mobile: '9810010000', corpCd: 'MRDN' }),
      ),
    );
    renderApp('/trips/K7Q2ZP', { roles: ['travel_admin'], corpCd: 'MRDN' });
    expect(await screen.findByText('Priya Nair')).toBeInTheDocument();
    expect(within(screen.getByRole('main')).getByRole('link', { name: 'Company bookings' })).toHaveAttribute('href', '/company');
  });
});

describe('Support', () => {
  const agent = { roles: ['support_agent'] };

  it('opens a booking by PNR', async () => {
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.get('/api/v2/bookings/K7Q2ZP', () => HttpResponse.json(booking())),
      http.get('/api/v2/trips/K7Q2ZP', () => HttpResponse.json(trip())),
      http.get('/api/v2/travellers/100231', () =>
        HttpResponse.json({ paxId: 100231, firstName: 'Priya', lastName: 'Nair', email: 'priya.nair@meridianbank.example', mobile: null, corpCd: 'MRDN' }),
      ),
    );
    renderApp('/support', agent);
    await userEvent.type(await screen.findByLabelText('PNR'), 'k7q2zp');
    await userEvent.click(screen.getByRole('button', { name: 'Find booking' }));

    expect(await screen.findByRole('heading', { name: 'K7Q2ZP' })).toBeInTheDocument();
    expect(await screen.findByText('Priya Nair')).toBeInTheDocument();
    expect(screen.getByText('priya.nair@meridianbank.example')).toBeInTheDocument();
    expect(await screen.findByText('Delayed +45 min')).toBeInTheDocument();
  });

  it('finds a traveller by e-mail and lists their bookings', async () => {
    const seen: URL[] = [];
    server.use(
      http.get('/api/v2/travellers', () =>
        HttpResponse.json({
          items: [{ paxId: 100231, firstName: 'Priya', lastName: 'Nair', email: 'priya.nair@meridianbank.example', mobile: null, corpCd: 'MRDN' }],
          page: 0,
          size: 20,
          total: 1,
        }),
      ),
      http.get('/api/v2/bookings', ({ request }) => {
        seen.push(new URL(request.url));
        return HttpResponse.json(page([booking()]));
      }),
    );
    renderApp('/support', agent);
    await userEvent.type(await screen.findByLabelText('Traveller e-mail'), 'priya.nair@meridianbank.example');
    await userEvent.click(screen.getByRole('button', { name: 'Find traveller' }));

    const found = within(await screen.findByRole('region', { name: 'Travellers found' }));
    await userEvent.click(await found.findByRole('button', { name: 'Show bookings' }));
    await waitFor(() => expect(seen[seen.length - 1]?.searchParams.get('paxId')).toBe('100231'));
    expect(screen.getByRole('link', { name: 'K7Q2ZP' })).toHaveAttribute('href', '/support/bookings/K7Q2ZP');
  });

  it('says so when no traveller has that e-mail', async () => {
    server.use(
      http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
      http.get('/api/v2/travellers', () => HttpResponse.json({ title: 'Not Found', status: 404 }, { status: 404 })),
    );
    renderApp('/support', agent);
    await userEvent.type(await screen.findByLabelText('Traveller e-mail'), 'nobody@example.com');
    await userEvent.click(screen.getByRole('button', { name: 'Find traveller' }));
    expect(await screen.findByText('No traveller with that e-mail address.')).toBeInTheDocument();
  });

  it('browses a company with the company filter', async () => {
    const seen: URL[] = [];
    server.use(
      http.get('/api/v2/bookings', ({ request }) => {
        seen.push(new URL(request.url));
        return HttpResponse.json(page([booking()]));
      }),
    );
    renderApp('/support', agent);
    await userEvent.selectOptions(await screen.findByLabelText('Company'), 'KSTL');
    await waitFor(() => expect(seen[seen.length - 1]?.searchParams.get('corpCd')).toBe('KSTL'));
  });
});
