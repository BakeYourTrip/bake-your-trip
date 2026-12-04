import { useRef, useState, type KeyboardEvent } from 'react';
import { Link } from 'react-router-dom';
import { useBookings } from '../../api/hooks';
import type { Booking } from '../../api/types';
import { AirlineMark } from '../../art/AirlineLogo';
import { AIRLINES } from '../../art/airlines';
import CityArt from '../../art/CityArt';
import Icon from '../../art/Icon';
import { NoTripsArt } from '../../art/Illustrations';
import EmptyState from '../../components/EmptyState';
import ErrorState from '../../components/ErrorState';
import MoneyText from '../../components/MoneyText';
import { Loading, Skeleton } from '../../components/Skeleton';
import StatusBadge from '../../components/StatusBadge';
import { CHANNEL } from '../../lib/codes';
import { cx } from '../../lib/cx';
import { formatShortDay, formatTime, todayIst } from '../../lib/format';
import { routeTitle, tabOf, type TripTab } from '../../lib/trips';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';
import styles from './MyTrips.module.css';

const TABS: Array<{ id: TripTab; label: string; empty: string }> = [
  { id: 'upcoming', label: 'Upcoming', empty: 'No upcoming trips.' },
  { id: 'past', label: 'Past', empty: 'No past trips yet.' },
  { id: 'cancelled', label: 'Cancelled', empty: 'No cancelled trips.' },
];

const PAGE_SIZE = 100;
const NO_FILTERS = {};

function airlineName(code: string): string {
  return AIRLINES.find((a) => a.code === code)?.name ?? code;
}

export function TripCard({ trip, href }: { trip: Booking; href: string }) {
  const segments = trip.segments ?? [];
  const first = segments[0];
  const last = segments[segments.length - 1];
  const title = routeTitle(segments);
  const destination = first && last ? (segments.length > 1 && last.to === first.from ? first.to : last.to) : null;
  return (
    <li className={styles.trip}>
      <div className={styles.thumb}>
        {destination ? <CityArt code={destination} className={styles.thumbArt} /> : <Icon name="plane" size={32} />}
        {destination && <span className={styles.thumbCode}>{destination}</span>}
      </div>
      <div className={styles.body}>
        <div className={styles.top}>
          <span className={styles.airline}>
            {first ? (
              <>
                <AirlineMark code={first.carrier} name={airlineName(first.carrier)} size={26} decorative />
                <span>
                  {airlineName(first.carrier)} {first.flightNo}
                </span>
              </>
            ) : (
              <span>{CHANNEL[trip.channel] ?? trip.channel} booking</span>
            )}
          </span>
          <StatusBadge kind="booking" code={trip.status} />
        </div>
        <Link className={styles.route} to={href}>
          {title || `Booking ${trip.pnr}`}
          <span className={ui.srOnly}>, reference {trip.pnr}</span>
        </Link>
        <div className={styles.when}>
          {first && (
            <>
              <span>
                <Icon name="calendar" size={16} /> {formatShortDay(first.departure)}
              </span>
              <span>
                <Icon name="clock" size={16} /> {formatTime(first.departure)}
              </span>
            </>
          )}
          <span className={styles.ref}>{trip.pnr}</span>
        </div>
        <div className={styles.bottom}>
          <span className={styles.total}>
            <MoneyText amount={trip.totalAmount} />
          </span>
        </div>
      </div>
    </li>
  );
}

function TripSkeleton() {
  return (
    <div className={styles.trip} aria-hidden="true">
      <Skeleton className={styles.thumb} radius="0" height="100%" />
      <div className={styles.body}>
        <Skeleton width="60%" height="1.2rem" />
        <Skeleton width="45%" height="1.6rem" />
        <Skeleton width="70%" height="1rem" />
      </div>
    </div>
  );
}

export default function MyTrips() {
  const bookings = useBookings(NO_FILTERS, 0, PAGE_SIZE);
  const [tab, setTab] = useState<TripTab>('upcoming');
  const buttons = useRef<Array<HTMLButtonElement | null>>([]);
  usePageTitle('My trips');

  function onKeyDown(event: KeyboardEvent, index: number) {
    const step = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
    if (!step) return;
    event.preventDefault();
    const next = (index + step + TABS.length) % TABS.length;
    setTab(TABS[next].id);
    buttons.current[next]?.focus();
  }

  const today = todayIst();
  const items = bookings.data?.items ?? [];
  const current = TABS.find((t) => t.id === tab) ?? TABS[0];
  const shown = items.filter((item) => tabOf(item, today) === tab);
  const countOf = (id: TripTab) => items.filter((item) => tabOf(item, today) === id).length;

  return (
    <div className={ui.page}>
      <div className={styles.head}>
        <h1>My trips</h1>
      </div>
      <div className={styles.tabs} role="tablist" aria-label="Trips">
        {TABS.map((t, index) => (
          <button
            key={t.id}
            ref={(el) => {
              buttons.current[index] = el;
            }}
            id={`tab-${t.id}`}
            type="button"
            role="tab"
            aria-selected={tab === t.id}
            aria-controls="trips-panel"
            tabIndex={tab === t.id ? 0 : -1}
            className={cx(styles.tab, tab === t.id && styles.selected)}
            onClick={() => setTab(t.id)}
            onKeyDown={(e) => onKeyDown(e, index)}
          >
            {t.label}
            {bookings.isSuccess && (
              <span className={styles.count} aria-hidden="true">
                {countOf(t.id)}
              </span>
            )}
          </button>
        ))}
      </div>
      <div id="trips-panel" role="tabpanel" aria-labelledby={`tab-${tab}`}>
        {bookings.isPending && (
          <Loading label="Loading your trips">
            <ul className={styles.list}>
              <TripSkeleton />
              <TripSkeleton />
            </ul>
          </Loading>
        )}
        {bookings.isError && <ErrorState art error={bookings.error} onRetry={() => bookings.refetch()} />}
        {bookings.isSuccess && shown.length === 0 && <EmptyState title={current.empty} art={<NoTripsArt />} />}
        {shown.length > 0 && (
          <ul className={styles.list}>
            {shown.map((trip) => (
              <TripCard key={trip.pnr} trip={trip} href={`/trips/${encodeURIComponent(trip.pnr)}`} />
            ))}
          </ul>
        )}
        {bookings.data && bookings.data.total > items.length && (
          <p className={ui.muted}>
            Showing your {items.length} most recent of {bookings.data.total} bookings.
          </p>
        )}
      </div>
    </div>
  );
}
