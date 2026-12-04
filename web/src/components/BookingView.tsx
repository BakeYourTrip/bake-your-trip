import { Link } from 'react-router-dom';
import { ApiError } from '../api/client';
import { useBooking, useTraveller, useTrip } from '../api/hooks';
import type { Booking, Segment, TripSegment } from '../api/types';
import AirlineLogo from '../art/AirlineLogo';
import { AIRLINES } from '../art/airlines';
import CityArt from '../art/CityArt';
import Icon from '../art/Icon';
import { NotFoundArt } from '../art/Illustrations';
import { cityName } from '../lib/airports';
import { CABIN, CHANNEL, REFUND_STATUS, lookup } from '../lib/codes';
import { cx } from '../lib/cx';
import { dayOf, formatDate, formatDateTime, formatShortDay, formatTicketNo, formatTime, fullName } from '../lib/format';
import { initials } from '../lib/people';
import { routeTitle } from '../lib/trips';
import { usePageTitle } from '../lib/usePageTitle';
import ui from '../styles/ui.module.css';
import EmptyState from './EmptyState';
import ErrorState from './ErrorState';
import MoneyText from './MoneyText';
import RouteLine from './RouteLine';
import { Loading, Skeleton } from './Skeleton';
import StatusBadge from './StatusBadge';
import styles from './BookingView.module.css';

type LiveSegment = Segment & Partial<Pick<TripSegment, 'flightStatus' | 'latestRefund'>>;

function airlineName(code: string): string {
  return AIRLINES.find((a) => a.code === code)?.name ?? code;
}

/** Booking segments carry fares and tickets; trip segments carry live status and refunds. Show both when both exist. */
function mergeSegments(booking: Booking, trip: { segments: TripSegment[] } | undefined): LiveSegment[] {
  const base = booking.segments ?? [];
  if (!trip) return base;
  const live = new Map(trip.segments.map((s) => [s.segId, s]));
  return base.map((s) => {
    const l = live.get(s.segId);
    return l ? { ...s, flightStatus: l.flightStatus, latestRefund: l.latestRefund } : s;
  });
}

function Segments({ segments }: { segments: LiveSegment[] }) {
  return (
    <ul className={styles.segments}>
      {segments.map((s) => {
        const nextDay = dayOf(s.arrival) > dayOf(s.departure);
        const flight = s.flightStatus;
        return (
          <li key={s.segId} className={styles.segment}>
            <div className={styles.segHead}>
              <span className={styles.route}>
                {cityName(s.from)} to {cityName(s.to)}
              </span>
              <span className={styles.flightNo}>{s.flightNo}</span>
            </div>
            <div className={styles.times}>
              <div className={styles.end}>
                <span className={styles.time}>{formatTime(s.departure)}</span>
                <span className={styles.code}>{s.from}</span>
              </div>
              <RouteLine above={formatShortDay(s.departure)} below={nextDay ? 'Arrives next day' : airlineName(s.carrier)} />
              <div className={cx(styles.end, styles.endRight)}>
                <span className={styles.time}>{formatTime(s.arrival)}</span>
                <span className={styles.code}>{s.to}</span>
              </div>
            </div>
            <div className={styles.badges}>
              <StatusBadge kind="booking" code={s.status} />
              {flight && (
                <StatusBadge
                  kind="flight"
                  code={flight.statusCd}
                  extra={flight.statusCd === 'DLY' && flight.delayMin > 0 ? `+${flight.delayMin} min` : undefined}
                />
              )}
            </div>
            <div className={styles.small}>
              <span>{CABIN[s.cabin] ?? s.cabin}</span>
              {s.ticketNo && <span>Ticket {formatTicketNo(s.ticketNo)}</span>}
              {flight?.updatedAt && <span>Status updated {formatDateTime(flight.updatedAt)}</span>}
            </div>
          </li>
        );
      })}
    </ul>
  );
}

function Refunds({ segments }: { segments: LiveSegment[] }) {
  const withRefund = segments.filter((s) => s.latestRefund);
  if (withRefund.length === 0) return <p className={styles.none}>None</p>;
  return (
    <ol className={styles.timeline}>
      {withRefund.map((s) => {
        const r = s.latestRefund!;
        const info = lookup(REFUND_STATUS, r.status);
        return (
          <li key={s.segId} className={cx(styles.step, styles[`tone${info.tone}`])}>
            <span className={styles.stepDot} aria-hidden="true" />
            <div className={styles.stepBody}>
              <div className={styles.stepTop}>
                <span className={styles.stepTitle}>
                  Refund {r.rfndRef}, {cityName(s.from)} to {cityName(s.to)}
                </span>
                <span className={styles.refundStatus}>{info.label}</span>
              </div>
              <div className={styles.stepMeta}>
                <MoneyText amount={r.amount} />
                {r.requestedAt && <span className={ui.muted}>Requested {formatDate(r.requestedAt)}</span>}
              </div>
            </div>
          </li>
        );
      })}
    </ol>
  );
}

function TravellerCard({ paxId }: { paxId: number }) {
  const traveller = useTraveller(paxId);
  return (
    <section className={ui.card} aria-labelledby="trip-traveller">
      <h2 id="trip-traveller" className={ui.cardTitle}>
        <span className={ui.cardIcon}>
          <Icon name="users" size={20} />
        </span>
        Traveller
      </h2>
      {traveller.isPending && <Loading label="Loading traveller" />}
      {traveller.isError && <ErrorState error={traveller.error} onRetry={() => traveller.refetch()} />}
      {traveller.data && (
        <ul className={styles.people}>
          <li className={styles.person}>
            <span className={styles.avatar} aria-hidden="true">
              {initials(fullName(traveller.data.firstName, traveller.data.lastName))}
            </span>
            <span className={styles.personText}>
              <span className={styles.personName}>{fullName(traveller.data.firstName, traveller.data.lastName)}</span>
              <span className={ui.muted}>{traveller.data.email}</span>
              <span className={ui.muted}>
                {traveller.data.mobile ? `${traveller.data.mobile} · ` : ''}
                {traveller.data.corpCd ?? 'Consumer'} · ID {traveller.data.paxId}
              </span>
            </span>
          </li>
        </ul>
      )}
    </section>
  );
}

interface BookingViewProps {
  pnr: string;
  back: { to: string; label: string };
  showTraveller?: boolean;
}

export default function BookingView({ pnr, back, showTraveller = false }: BookingViewProps) {
  const booking = useBooking(pnr);
  const trip = useTrip(pnr);
  usePageTitle(pnr ? `Trip ${pnr}` : 'Trip');

  const backLink = (
    <Link className={ui.backLink} to={back.to}>
      <Icon name="arrow-left" size={18} />
      {back.label}
    </Link>
  );

  if (booking.isPending) {
    return (
      <div className={ui.page}>
        <Loading label="Loading your trip">
          <Skeleton height="12rem" radius="1.75rem" />
        </Loading>
      </div>
    );
  }

  if (booking.isError) {
    const notFound = booking.error instanceof ApiError && booking.error.status === 404;
    return (
      <div className={ui.page}>
        {backLink}
        {notFound ? (
          <EmptyState title="We can't find that booking" art={<NotFoundArt />}>
            <p>There is no booking {pnr} that you can see. Check the reference and try again.</p>
          </EmptyState>
        ) : (
          <ErrorState art error={booking.error} onRetry={() => booking.refetch()} />
        )}
      </div>
    );
  }

  const b = booking.data;
  const segments = mergeSegments(b, trip.data);
  const first = segments[0];
  const last = segments[segments.length - 1];
  const destination = first && last ? (segments.length > 1 && last.to === first.from ? first.to : last.to) : 'DEL';
  const title = routeTitle(segments);
  const carrier = first?.carrier;

  return (
    <div className={ui.page}>
      {backLink}

      <section className={styles.hero} aria-label="Booking">
        <CityArt code={destination} className={styles.heroArt} />
        <div className={styles.heroScrim} />
        <div className={styles.heroInner}>
          <div className={styles.heroText}>
            <h1 className={styles.heroTitle}>{b.pnr}</h1>
            {title && <p className={styles.heroRoute}>{title}</p>}
            <div className={styles.heroChips}>
              <span className={styles.pnr}>{CHANNEL[b.channel] ?? b.channel} booking</span>
              <StatusBadge kind="booking" code={b.status} />
            </div>
          </div>
        </div>
      </section>

      <div className={styles.grid}>
        <div className={styles.main}>
          <section className={ui.card} aria-labelledby="trip-flights">
            <h2 id="trip-flights" className={ui.cardTitle}>
              <span className={ui.cardIcon}>
                <Icon name="plane" size={20} />
              </span>
              Flights
            </h2>
            {segments.length > 0 ? <Segments segments={segments} /> : <p className={styles.none}>No flights on this booking.</p>}
            {trip.isError && <ErrorState error={trip.error} onRetry={() => trip.refetch()} />}
          </section>

          <section className={ui.card} aria-labelledby="trip-refunds">
            <h2 id="trip-refunds" className={ui.cardTitle}>
              <span className={ui.cardIcon}>
                <Icon name="refund" size={20} />
              </span>
              Refunds
            </h2>
            {trip.isPending ? <Loading label="Loading refunds" /> : <Refunds segments={segments} />}
          </section>

          {showTraveller && <TravellerCard paxId={b.paxId} />}
        </div>

        <div className={styles.side}>
          <section className={ui.card} aria-label="Booking details">
            {carrier && <AirlineLogo code={carrier} name={airlineName(carrier)} variant="full" size={40} />}
            <dl className={ui.facts}>
              {carrier && (
                <>
                  <dt>Airline</dt>
                  <dd>{airlineName(carrier)}</dd>
                </>
              )}
              <dt>Booked</dt>
              <dd>{formatDateTime(b.createdAt)}</dd>
              {b.corpCd && (
                <>
                  <dt>Company</dt>
                  <dd>{b.corpCd}</dd>
                </>
              )}
              <dt>Total</dt>
              <dd className={styles.total}>
                <MoneyText amount={b.totalAmount} />
              </dd>
              <dt>Convenience fee</dt>
              <dd>
                <MoneyText amount={b.convenienceFee} />
              </dd>
            </dl>
          </section>

          {segments.length > 0 && (
            <section className={ui.card} aria-labelledby="trip-fares">
              <h2 id="trip-fares" className={ui.cardTitle}>
                <span className={ui.cardIcon}>
                  <Icon name="receipt" size={20} />
                </span>
                Fares
              </h2>
              <ul className={styles.lines}>
                {segments.map((s) => (
                  <li key={s.segId} className={styles.fee}>
                    <span>
                      {s.from} to {s.to}, fare
                    </span>
                    <MoneyText amount={s.baseFare} />
                  </li>
                ))}
                {segments.map((s) => (
                  <li key={`t-${s.segId}`} className={styles.fee}>
                    <span>
                      {s.from} to {s.to}, tax
                    </span>
                    <MoneyText amount={s.tax} />
                  </li>
                ))}
              </ul>
            </section>
          )}
        </div>
      </div>
    </div>
  );
}
