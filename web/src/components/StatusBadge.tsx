import Icon from '../art/Icon';
import { BOOKING_STATUS, FLIGHT_STATUS, REFUND_STATUS, lookup, type CodeInfo } from '../lib/codes';
import { cx } from '../lib/cx';
import styles from './StatusBadge.module.css';

export type StatusKind = 'booking' | 'refund' | 'flight';

const TABLES: Record<StatusKind, Record<string, CodeInfo>> = {
  booking: BOOKING_STATUS,
  refund: REFUND_STATUS,
  flight: FLIGHT_STATUS,
};

export function statusLabel(kind: StatusKind, code: string): string {
  return lookup(TABLES[kind], code).label;
}

interface StatusBadgeProps {
  kind?: StatusKind;
  code: string | null | undefined;
  /** Extra words after the label, for example "+45 min" on a delayed flight. */
  extra?: string;
}

/** A status chip: the plain-language meaning first, the code beside it. Never colour alone. */
export default function StatusBadge({ kind = 'booking', code, extra }: StatusBadgeProps) {
  const entry = lookup(TABLES[kind], code);
  return (
    <span className={cx(styles.badge, styles[entry.tone])} data-code={code ?? ''}>
      <Icon name={entry.icon} size={14} strokeWidth={2.2} />
      {entry.label}
      {extra ? ` ${extra}` : ''}
      {code && <span className={styles.code}>{code}</span>}
    </span>
  );
}
