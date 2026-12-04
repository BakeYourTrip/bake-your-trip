import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { page } from './fixtures';
import { renderApp } from './render';
import { server } from './server';

function quietApi() {
  server.use(
    http.get('/api/v2/bookings', () => HttpResponse.json(page([]))),
    http.get('/api/v2/refunds', () => HttpResponse.json(page([]))),
    http.get('/api/v2/admin/params', () => HttpResponse.json([])),
  );
}

function mainNav() {
  return within(screen.getByRole('navigation', { name: 'Main' }));
}

describe('signed out', () => {
  it('shows the landing page with a sign-in button', async () => {
    const auth = renderApp('/', null);
    expect(await screen.findByRole('heading', { name: 'Your trips, in one place' })).toBeInTheDocument();
    await userEvent.click(screen.getAllByRole('button', { name: 'Sign in' })[0]);
    expect(auth.login).toHaveBeenCalled();
    expect(screen.queryByRole('button', { name: /Ask BYT/ })).not.toBeInTheDocument();
  });

  it('sends a protected page to sign-in', async () => {
    const auth = renderApp('/trips', null);
    expect(await screen.findByText('Taking you to sign in…')).toBeInTheDocument();
    expect(auth.login).toHaveBeenCalled();
  });
});

describe('role based navigation', () => {
  it.each([
    ['traveller', ['My trips'], ['Company bookings', 'Support', 'Refund queue', 'Parameters']],
    ['travel_admin', ['Company bookings'], ['My trips', 'Support', 'Refund queue', 'Parameters']],
    ['support_agent', ['Support'], ['My trips', 'Company bookings', 'Refund queue', 'Parameters']],
    ['support_supervisor', ['Support', 'Parameters'], ['My trips', 'Company bookings', 'Refund queue']],
    ['finance_approver', ['Refund queue'], ['My trips', 'Company bookings', 'Support', 'Parameters']],
  ])('%s sees only the pages for the role', async (role, shown, hidden) => {
    quietApi();
    renderApp('/nowhere', { roles: [role], corpCd: role === 'travel_admin' ? 'MRDN' : null });
    await screen.findByRole('heading', { name: 'This page does not exist.' });
    for (const name of shown) expect(mainNav().getByRole('link', { name })).toBeInTheDocument();
    for (const name of hidden) expect(mainNav().queryByRole('link', { name })).not.toBeInTheDocument();
  });

  it('lands each role on its own page', async () => {
    quietApi();
    renderApp('/', { roles: ['finance_approver'] });
    expect(await screen.findByRole('heading', { name: 'Refund queue' })).toBeInTheDocument();
  });
});

describe('page access', () => {
  it.each([
    ['/refunds', 'traveller'],
    ['/admin/params', 'support_agent'],
    ['/support', 'traveller'],
    ['/company', 'support_supervisor'],
    ['/trips', 'finance_approver'],
  ])('%s is closed to %s', async (path, role) => {
    quietApi();
    renderApp(path, { roles: [role] });
    expect(await screen.findByText('No access to this page')).toBeInTheDocument();
  });

  it('opens the parameters page to a supervisor', async () => {
    quietApi();
    renderApp('/admin/params', { roles: ['support_supervisor'] });
    expect(await screen.findByRole('heading', { name: 'Parameters' })).toBeInTheDocument();
  });

  it('tells an account with no web role that it has no access', async () => {
    renderApp('/', { roles: ['ops_analyst'] });
    expect(await screen.findByText('No access to this page')).toBeInTheDocument();
  });

  it('offers sign out from the account menu', async () => {
    quietApi();
    const auth = renderApp('/trips', { roles: ['traveller'], name: 'Asha Sharma' });
    await userEvent.click(await screen.findByRole('button', { name: /Asha Sharma/ }));
    await userEvent.click(screen.getByRole('menuitem', { name: 'Sign out' }));
    expect(auth.logout).toHaveBeenCalled();
  });
});
