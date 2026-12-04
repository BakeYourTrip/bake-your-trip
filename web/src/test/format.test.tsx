import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import MoneyText from '../components/MoneyText';
import StatusBadge from '../components/StatusBadge';
import { addDaysIso, dayOf, formatDate, formatDateTime, formatInr, formatShortDay, formatTicketNo, formatTime } from '../lib/format';

describe('MoneyText', () => {
  it('groups digits the Indian way', () => {
    render(<MoneyText amount="1234567.50" />);
    expect(screen.getByText('₹12,34,567.50')).toBeInTheDocument();
  });

  it('keeps two decimals for rupee strings', () => {
    expect(formatInr('8450.00')).toBe('₹8,450.00');
    expect(formatInr('199')).toBe('₹199.00');
    expect(formatInr('0.5')).toBe('₹0.50');
  });

  it('rounds to whole rupees when asked', () => {
    render(<MoneyText amount={4850.4} whole />);
    expect(screen.getByText('₹4,850')).toBeInTheDocument();
  });

  it('shows nothing for a missing amount', () => {
    expect(formatInr(null)).toBe('');
    expect(formatInr('')).toBe('');
  });
});

describe('India time', () => {
  it('shows an offset time as written', () => {
    expect(formatTime('2026-12-04T07:10:00+05:30')).toBe('07:10');
    expect(formatDate('2026-12-04T07:10:00+05:30')).toBe('04 Dec 2026');
    expect(formatDateTime('2026-12-04T07:10:00+05:30')).toBe('04 Dec 2026, 07:10 IST');
    expect(formatShortDay('2026-12-04T07:10:00+05:30')).toBe('Fri 04 Dec');
  });

  it('converts a UTC instant to India time', () => {
    expect(formatTime('2026-12-04T01:40:00Z')).toBe('07:10');
    expect(formatDateTime('2026-12-03T20:00:00Z')).toBe('04 Dec 2026, 01:30 IST');
  });

  it('finds the India calendar day around midnight', () => {
    expect(dayOf('2026-12-04T23:30:00Z')).toBe('2026-12-05');
    expect(dayOf('2026-12-04T00:10:00+05:30')).toBe('2026-12-04');
  });

  it('returns nothing for an empty or invalid value', () => {
    expect(formatTime('')).toBe('');
    expect(formatTime(null)).toBe('');
    expect(formatDate('not a date')).toBe('');
  });

  it('moves dates across month and year ends', () => {
    expect(addDaysIso('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDaysIso('2026-03-01', -1)).toBe('2026-02-28');
  });

  it('spaces the airline prefix of a ticket number', () => {
    expect(formatTicketNo('9012345678901')).toBe('901 2345678901');
  });
});

describe('StatusBadge', () => {
  it.each([
    ['booking', 'HK', 'Confirmed'],
    ['booking', 'TK', 'Schedule change accepted'],
    ['booking', 'XX', 'Cancelled'],
    ['booking', 'UN', 'Cancelled by airline'],
    ['booking', 'RF', 'Refunded'],
    ['refund', 'P', 'Pending approval'],
    ['refund', 'A', 'Approved'],
    ['refund', 'R', 'Rejected'],
    ['refund', 'D', 'Disbursed'],
    ['refund', 'X', 'Withdrawn'],
    ['flight', 'ONT', 'On time'],
    ['flight', 'DLY', 'Delayed'],
    ['flight', 'CNX', 'Cancelled'],
    ['flight', 'DIV', 'Diverted'],
  ] as const)('labels %s code %s as %s and shows the code', (kind, code, label) => {
    const { container } = render(<StatusBadge kind={kind} code={code} />);
    expect(screen.getByText(label)).toBeInTheDocument();
    expect(container.querySelector('[data-code]')).toHaveAttribute('data-code', code);
    expect(screen.getByText(code)).toBeInTheDocument();
  });

  it('shows an unknown code as itself', () => {
    render(<StatusBadge code="ZZ" />);
    expect(screen.getAllByText('ZZ').length).toBeGreaterThan(0);
  });
});
