import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { page, refund } from './fixtures';
import { renderApp } from './render';
import { server } from './server';

const finance = { roles: ['finance_approver'] };

describe('Refund queue', () => {
  it('lists pending refunds with amounts and the requester', async () => {
    let status: string | null = null;
    server.use(
      http.get('/api/v2/refunds', ({ request }) => {
        status = new URL(request.url).searchParams.get('status');
        return HttpResponse.json(page([refund()]));
      }),
    );
    renderApp('/refunds', finance);
    const table = within(await screen.findByRole('table', { name: 'Refund requests' }));
    expect(table.getByText('RF00048213')).toBeInTheDocument();
    expect(table.getByText('K7Q2ZP')).toBeInTheDocument();
    expect(table.getByText('₹8,620.00')).toBeInTheDocument();
    expect(table.getByText('₹830.00')).toBeInTheDocument();
    expect(table.getByText('by desk')).toBeInTheDocument();
    expect(table.getByText('Voluntary')).toBeInTheDocument();
    expect(status).toBe('P');
  });

  it('approves a refund and refreshes the queue', async () => {
    let approved = false;
    let method = '';
    server.use(
      http.get('/api/v2/refunds', () => HttpResponse.json(page(approved ? [] : [refund()]))),
      http.post('/api/v2/refunds/RF00048213/approve', ({ request }) => {
        approved = true;
        method = request.method;
        return HttpResponse.json(refund({ status: 'A' }));
      }),
    );
    renderApp('/refunds', finance);
    await userEvent.click(await screen.findByRole('button', { name: 'Approve refund RF00048213' }));
    expect(await screen.findByText('Nothing in this queue')).toBeInTheDocument();
    expect(method).toBe('POST');
  });

  it('rejects a refund', async () => {
    let rejected = false;
    server.use(
      http.get('/api/v2/refunds', () => HttpResponse.json(page(rejected ? [] : [refund()]))),
      http.post('/api/v2/refunds/RF00048213/reject', () => {
        rejected = true;
        return HttpResponse.json(refund({ status: 'R' }));
      }),
    );
    renderApp('/refunds', finance);
    await userEvent.click(await screen.findByRole('button', { name: 'Reject refund RF00048213' }));
    await waitFor(() => expect(rejected).toBe(true));
    expect(await screen.findByText('Nothing in this queue')).toBeInTheDocument();
  });

  it('shows the reason when a decision is refused', async () => {
    server.use(
      http.get('/api/v2/refunds', () => HttpResponse.json(page([refund()]))),
      http.post('/api/v2/refunds/RF00048213/approve', () =>
        HttpResponse.json({ title: 'Conflict', status: 409, detail: 'This refund was already decided.', code: 'RF-409' }, { status: 409 }),
      ),
    );
    renderApp('/refunds', finance);
    await userEvent.click(await screen.findByRole('button', { name: 'Approve refund RF00048213' }));
    expect(await screen.findByText('This refund was already decided.')).toBeInTheDocument();
  });

  it('offers no decision on a refund that is not pending', async () => {
    server.use(http.get('/api/v2/refunds', () => HttpResponse.json(page([refund({ status: 'D' })]))));
    renderApp('/refunds', finance);
    expect(await screen.findByText('No decision needed')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Approve refund/ })).not.toBeInTheDocument();
  });

  it('asks for another status when the filter changes', async () => {
    const seen: string[] = [];
    server.use(
      http.get('/api/v2/refunds', ({ request }) => {
        seen.push(new URL(request.url).searchParams.get('status') ?? '');
        return HttpResponse.json(page([]));
      }),
    );
    renderApp('/refunds', finance);
    await userEvent.selectOptions(await screen.findByLabelText('Show refunds that are'), 'D');
    await waitFor(() => expect(seen).toContain('D'));
  });
});
