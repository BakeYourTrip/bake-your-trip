import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import type { AppParam } from '../api/types';
import { renderApp } from './render';
import { server } from './server';

const supervisor = { roles: ['support_supervisor'] };

const PARAMS: AppParam[] = [
  { name: 'ASK_BYT_MODE', value: 'legacy', updatedBy: 'admin', updatedAt: '2026-11-20T10:00:00+05:30' },
  { name: 'ASK_BYT_DESK_TIMEOUT_MS', value: '8000', updatedBy: null, updatedAt: null },
];

describe('Parameters', () => {
  it('lists the parameters with who changed them', async () => {
    server.use(http.get('/api/v2/admin/params', () => HttpResponse.json(PARAMS)));
    renderApp('/admin/params', supervisor);
    expect(await screen.findByLabelText('ASK_BYT_MODE')).toHaveValue('legacy');
    expect(screen.getByLabelText('ASK_BYT_DESK_TIMEOUT_MS')).toHaveValue('8000');
    expect(screen.getByText('20 Nov 2026, 10:00 IST')).toBeInTheDocument();
  });

  it('saves only a changed value', async () => {
    let body: { value?: string } = {};
    let current = PARAMS;
    server.use(
      http.get('/api/v2/admin/params', () => HttpResponse.json(current)),
      http.put('/api/v2/admin/params/ASK_BYT_MODE', async ({ request }) => {
        body = (await request.json()) as typeof body;
        current = [{ ...PARAMS[0], value: body.value ?? '', updatedBy: 'ops.super' }, PARAMS[1]];
        return HttpResponse.json(current[0]);
      }),
    );
    renderApp('/admin/params', supervisor);
    const save = await screen.findByRole('button', { name: 'Save ASK_BYT_MODE' });
    expect(save).toBeDisabled();

    const input = screen.getByLabelText('ASK_BYT_MODE');
    await userEvent.clear(input);
    await userEvent.type(input, 'shadow');
    expect(save).toBeEnabled();
    await userEvent.click(save);

    expect(await screen.findByText('ops.super')).toBeInTheDocument();
    expect(body.value).toBe('shadow');
    expect(screen.getByLabelText('ASK_BYT_MODE')).toHaveValue('shadow');
  });

  it('shows why a save was refused', async () => {
    server.use(
      http.get('/api/v2/admin/params', () => HttpResponse.json(PARAMS)),
      http.put('/api/v2/admin/params/ASK_BYT_MODE', () =>
        HttpResponse.json({ title: 'Bad Request', status: 400, detail: 'ASK_BYT_MODE must be legacy, shadow or desk.', code: 'PM-400' }, { status: 400 }),
      ),
    );
    renderApp('/admin/params', supervisor);
    const input = await screen.findByLabelText('ASK_BYT_MODE');
    await userEvent.clear(input);
    await userEvent.type(input, 'loud');
    await userEvent.click(screen.getByRole('button', { name: 'Save ASK_BYT_MODE' }));
    expect(await screen.findByText('ASK_BYT_MODE must be legacy, shadow or desk.')).toBeInTheDocument();
  });
});
