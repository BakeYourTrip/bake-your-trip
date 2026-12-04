import { describe, expect, it } from 'vitest';
import { addDaysIso } from '../lib/format';
import { initials } from '../lib/people';

describe('initials', () => {
  it('uses the first and last word', () => {
    expect(initials('Priya Nair')).toBe('PN');
    expect(initials('  anil kumar sharma ')).toBe('AS');
  });

  it('handles one word and no name', () => {
    expect(initials('Meera')).toBe('M');
    expect(initials('')).toBe('?');
  });
});

describe('addDaysIso', () => {
  it('moves across month and year ends', () => {
    expect(addDaysIso('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDaysIso('2026-03-01', -1)).toBe('2026-02-28');
    expect(addDaysIso('2026-11-26', 7)).toBe('2026-12-03');
  });
});
