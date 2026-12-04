const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/** INR with Indian digit grouping: 1234567.5 becomes ₹12,34,567.50. Amounts arrive from the API as rupee strings. */
export function formatInr(amount: number | string | null | undefined, options: { whole?: boolean } = {}): string {
  if (amount === null || amount === undefined || amount === '') return '';
  const value = Number(amount);
  if (!Number.isFinite(value)) return '';
  const fixed = options.whole ? Math.round(Math.abs(value)).toString() : Math.abs(value).toFixed(2);
  const [integer, decimals] = fixed.split('.');
  const head = integer.slice(0, -3);
  const tail = integer.slice(-3);
  const grouped = head ? `${head.replace(/\B(?=(\d{2})+(?!\d))/g, ',')},${tail}` : tail;
  const sign = value < 0 ? '-' : '';
  return `${sign}₹${grouped}${decimals ? `.${decimals}` : ''}`;
}

const istParts = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Kolkata',
  year: 'numeric',
  month: 'numeric',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  weekday: 'short',
});

interface IstParts {
  y: string;
  m: number;
  d: string;
  hh: string;
  mm: string;
  weekday: string;
}

/** The calendar fields of an instant as seen in India. */
function ist(iso: string | null | undefined): IstParts | null {
  if (!iso) return null;
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  const out: Record<string, string> = {};
  for (const p of istParts.formatToParts(date)) out[p.type] = p.value;
  return { y: out.year, m: Number(out.month), d: out.day.padStart(2, '0'), hh: out.hour, mm: out.minute, weekday: out.weekday };
}

/** 24-hour India time: 2026-12-04T07:10:00+05:30 becomes 07:10. */
export function formatTime(iso: string | null | undefined): string {
  const p = ist(iso);
  return p ? `${p.hh}:${p.mm}` : '';
}

/** 04 Dec 2026, in India time. */
export function formatDate(iso: string | null | undefined): string {
  const p = ist(iso);
  return p ? `${p.d} ${MONTHS[p.m - 1]} ${p.y}` : '';
}

/** Fri 04 Dec, in India time. */
export function formatShortDay(iso: string | null | undefined): string {
  const p = ist(iso);
  return p ? `${p.weekday} ${p.d} ${MONTHS[p.m - 1]}` : '';
}

/** 04 Dec 2026, 07:10 IST */
export function formatDateTime(iso: string | null | undefined): string {
  const p = ist(iso);
  return p ? `${p.d} ${MONTHS[p.m - 1]} ${p.y}, ${p.hh}:${p.mm} IST` : '';
}

/** The India calendar day of an instant as yyyy-MM-dd. */
export function dayOf(iso: string | null | undefined): string {
  const p = ist(iso);
  return p ? `${p.y}-${String(p.m).padStart(2, '0')}-${p.d}` : '';
}

/** Today in India as yyyy-MM-dd. */
export function todayIst(): string {
  return dayOf(new Date().toISOString());
}

/** A yyyy-MM-dd date moved by a number of days: ('2026-12-31', 1) is 2027-01-01. */
export function addDaysIso(iso: string, days: number): string {
  const [y, m, d] = iso.split('-').map(Number);
  const next = new Date(Date.UTC(y, m - 1, d + days));
  const month = String(next.getUTCMonth() + 1).padStart(2, '0');
  const day = String(next.getUTCDate()).padStart(2, '0');
  return `${next.getUTCFullYear()}-${month}-${day}`;
}

/** 9011234567890 becomes 901 1234567890. */
export function formatTicketNo(ticketNo: string): string {
  return ticketNo.length > 3 ? `${ticketNo.slice(0, 3)} ${ticketNo.slice(3)}` : ticketNo;
}

export function newSessionId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = Math.floor(Math.random() * 16);
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}

export function fullName(first: string, last: string): string {
  return `${first} ${last}`.trim();
}
