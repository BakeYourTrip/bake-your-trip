import type { IconName } from '../art/Icon';

export type Tone = 'green' | 'amber' | 'red' | 'blue' | 'grey';

export interface CodeInfo {
  label: string;
  tone: Tone;
  icon: IconName;
}

/** BKG_STAT_CD and SEG_STAT_CD. */
export const BOOKING_STATUS: Record<string, CodeInfo> = {
  HK: { label: 'Confirmed', tone: 'green', icon: 'check' },
  TK: { label: 'Schedule change accepted', tone: 'amber', icon: 'clock' },
  XX: { label: 'Cancelled', tone: 'grey', icon: 'close' },
  UN: { label: 'Cancelled by airline', tone: 'red', icon: 'alert' },
  RF: { label: 'Refunded', tone: 'blue', icon: 'refund' },
};

/** RFND_REQ.STS. */
export const REFUND_STATUS: Record<string, CodeInfo> = {
  P: { label: 'Pending approval', tone: 'amber', icon: 'clock' },
  A: { label: 'Approved', tone: 'blue', icon: 'check' },
  R: { label: 'Rejected', tone: 'red', icon: 'close' },
  D: { label: 'Disbursed', tone: 'green', icon: 'refund' },
  X: { label: 'Withdrawn', tone: 'grey', icon: 'close' },
};

/** FLT_STAT.STS_CD. */
export const FLIGHT_STATUS: Record<string, CodeInfo> = {
  ONT: { label: 'On time', tone: 'green', icon: 'check' },
  DLY: { label: 'Delayed', tone: 'amber', icon: 'clock' },
  CNX: { label: 'Cancelled', tone: 'red', icon: 'close' },
  DIV: { label: 'Diverted', tone: 'amber', icon: 'alert' },
};

/** RFND_REQ.RSN_CD. */
export const REFUND_REASON: Record<string, string> = {
  VOL: 'Voluntary',
  INV: 'Airline cancelled',
  SCH: 'Schedule change',
  MED: 'Medical',
  DUP: 'Duplicate',
};

export const CHANNEL: Record<string, string> = {
  WEB: 'Web',
  APP: 'App',
  CORP: 'Corporate',
  AGT: 'Agent',
};

export const CABIN: Record<string, string> = {
  Y: 'Economy',
  W: 'Premium economy',
  J: 'Business',
};

export function lookup(table: Record<string, CodeInfo>, code: string | null | undefined): CodeInfo {
  if (!code) return { label: 'Unknown', tone: 'grey', icon: 'info' };
  return table[code] ?? { label: code, tone: 'grey', icon: 'info' };
}

/** A booking that has been cancelled, refunded or cancelled by the airline. */
export function isEnded(status: string): boolean {
  return status === 'XX' || status === 'UN' || status === 'RF';
}
