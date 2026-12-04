export type Role = 'traveller' | 'travel_admin' | 'support_agent' | 'support_supervisor' | 'finance_approver';

export const SUPPORT_ROLES: string[] = ['support_agent', 'support_supervisor'];

export interface Identity {
  username: string;
  name: string;
  email: string;
  roles: string[];
  corpCd: string | null;
}

export function hasAny(identity: Identity | null, wanted: readonly string[]): boolean {
  if (!identity) return false;
  return wanted.some((r) => identity.roles.includes(r));
}

/** Where a signed-in user lands, in order of how specialised each role is. */
export function homePath(identity: Identity | null): string | null {
  if (!identity) return null;
  if (hasAny(identity, ['support_supervisor', 'support_agent'])) return '/support';
  if (hasAny(identity, ['finance_approver'])) return '/refunds';
  if (hasAny(identity, ['travel_admin'])) return '/company';
  if (hasAny(identity, ['traveller'])) return '/trips';
  return null;
}

const LABELS: Array<[string, string]> = [
  ['support_supervisor', 'Support supervisor'],
  ['support_agent', 'Support agent'],
  ['finance_approver', 'Finance approver'],
  ['travel_admin', 'Travel admin'],
  ['traveller', 'Traveller'],
];

/** The most specific role of the user in words, for the account menu. */
export function roleLabel(identity: Identity): string {
  return LABELS.find(([role]) => identity.roles.includes(role))?.[1] ?? 'Signed in';
}
