import type { Booking, Segment } from '../api/types';
import { cityName } from './airports';
import { isEnded } from './codes';
import { dayOf } from './format';

export type TripTab = 'upcoming' | 'past' | 'cancelled';

type Leg = Pick<Segment, 'from' | 'to' | 'departure'>;

/** "Delhi to Mumbai", or "Delhi to Mumbai and back" when the last flight returns to the start. */
export function routeTitle(segments: Leg[] | undefined): string {
  if (!segments || segments.length === 0) return '';
  const first = segments[0];
  const last = segments[segments.length - 1];
  if (segments.length > 1 && last.to === first.from) return `${cityName(first.from)} to ${cityName(first.to)} and back`;
  return `${cityName(first.from)} to ${cityName(last.to)}`;
}

/** The airport codes of the whole trip: DEL → BOM → DEL. */
export function routeCodes(segments: Leg[] | undefined): string[] {
  if (!segments || segments.length === 0) return [];
  return [segments[0].from, ...segments.map((s) => s.to)];
}

export function tabOf(booking: Booking, today: string): TripTab {
  if (isEnded(booking.status)) return 'cancelled';
  const segments = booking.segments;
  if (!segments || segments.length === 0) return 'upcoming';
  return dayOf(segments[segments.length - 1].departure) >= today ? 'upcoming' : 'past';
}
