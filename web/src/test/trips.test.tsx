import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { booking, page, segment, trip } from './fixtures';
import { renderApp } from './render';
import { server } from './server';

const traveller = { roles: ['traveller'] };

describe('My trips', () => {
  it('lists bookings under upcoming, past and cancelled', async () => {
    server.use(
      http.get('/api/v2/bookings', () =>
        HttpResponse.json(
          page([
            booking({ pnr: 'UPCOM1', segments: [segment({ departure: '2099-01-10T07:10:00+05:30', arrival: '2099-01-10T09:20:00+05:30' })] }),
            booking({ pnr: 'PAST01', segments: [segment({ departure: '2020-01-10T07:10:00+05:30', arrival: '2020-01-10T09:20:00+05:30' })] }),
            booking({ pnr: 'CANC01', status: 'XX', statusText: 'Cancelled' }),
          ]),
        ),
      ),
    );
    renderApp('/trips', traveller);

    expect(await screen.findByRole('link', { name: /Delhi to Mumbai.*UPCOM1/ })).toHaveAttribute('href', '/trips/UPCOM1');
    expect(screen.queryByRole('link', { name: /PAST01/ })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole('tab', { name: /Past/ }));
    expect(screen.getByRole('link', { name: /PAST01/ })).toBeInTheDocument();

    await userEvent.click(screen.getByRole('tab', { name: /Cancelled/ }));
    expect(screen.getByRole('link', { name: /CANC01/ })).toBeInTheDocument();
  });

  it('sends the access token and shows an empty message', async () => {
    let auth: string | null = null;
    server.use(
      http.get('/api/v2/bookings', ({ request }) => {
        auth = request.headers.get('Authorization');
        return HttpResponse.json(page([]));
      }),
    );
    renderApp('/trips', traveller);
    expect(await screen.findByText('No upcoming trips.')).toBeInTheDocument();
    expect(auth).toBe('Bearer test-token');
  });

  it('shows the problem detail when loading fails', async () => {
    server.use(
      http.get('/api/v2/bookings', () =>
        HttpResponse.json({ type: 'about:blank', title: 'Unavailable', status: 503, detail: 'Bookings are being updated.', code: 'BK-503' }, { status: 503 }),
      ),
    );
    renderApp('/trips', traveller);
    expect(await screen.findByText('Bookings are being updated.')).toBeInTheDocument();
  });
});

describe('Trip detail', () => {
  function handlers() {
    server.use(
      http.get('/api/v2/bookings/K7Q2ZP', () => HttpResponse.json(booking())),
      http.get('/api/v2/trips/K7Q2ZP', () => HttpResponse.json(trip())),
    );
  }

  it('shows the flights with live status, ticket and amounts', async () => {
    handlers();
    renderApp('/trips/K7Q2ZP', traveller);

    expect(await screen.findByRole('heading', { name: 'K7Q2ZP' })).toBeInTheDocument();
    const flights = within(await screen.findByRole('region', { name: 'Flights' }));
    expect(flights.getByText('Z1 412')).toBeInTheDocument();
    expect(flights.getByText('07:10')).toBeInTheDocument();
    expect(flights.getByText('09:20')).toBeInTheDocument();
    expect(flights.getByText('Delayed +45 min')).toBeInTheDocument();
    expect(flights.getByText('Confirmed')).toBeInTheDocument();
    expect(flights.getByText('Ticket 901 2345678901')).toBeInTheDocument();
    expect(screen.getAllByText('₹18,450.00').length).toBeGreaterThan(0);
    expect(screen.getByText('₹350.00')).toBeInTheDocument();
  });

  it('shows the latest refund of a segment with its status', async () => {
    handlers();
    renderApp('/trips/K7Q2ZP', traveller);
    const refunds = within(await screen.findByRole('region', { name: 'Refunds' }));
    expect(await refunds.findByText(/Refund RF00048213/)).toBeInTheDocument();
    expect(refunds.getByText('Pending approval')).toBeInTheDocument();
    expect(refunds.getByText('₹8,620.00')).toBeInTheDocument();
  });

  it('says so when the booking is not visible to the caller', async () => {
    server.use(
      http.get('/api/v2/bookings/NOPE12', () => HttpResponse.json({ title: 'Not Found', status: 404, detail: 'Booking not found', code: 'BK-404' }, { status: 404 })),
      http.get('/api/v2/trips/NOPE12', () => HttpResponse.json({ title: 'Not Found', status: 404 }, { status: 404 })),
    );
    renderApp('/trips/NOPE12', traveller);
    expect(await screen.findByText("We can't find that booking")).toBeInTheDocument();
  });

  it('keeps showing the booking when the live status call fails', async () => {
    server.use(
      http.get('/api/v2/bookings/K7Q2ZP', () => HttpResponse.json(booking())),
      http.get('/api/v2/trips/K7Q2ZP', () => HttpResponse.json({ title: 'Bad Gateway', status: 502, detail: 'Live status is unavailable.' }, { status: 502 })),
    );
    renderApp('/trips/K7Q2ZP', traveller);
    expect(await screen.findByText('Z1 412')).toBeInTheDocument();
    expect(await screen.findByText('Live status is unavailable.')).toBeInTheDocument();
  });
});
