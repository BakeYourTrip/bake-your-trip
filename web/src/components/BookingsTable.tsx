import { Link } from 'react-router-dom';
import type { Booking } from '../api/types';
import { NoTripsArt } from '../art/Illustrations';
import { CHANNEL } from '../lib/codes';
import { formatDate } from '../lib/format';
import { routeTitle } from '../lib/trips';
import ui from '../styles/ui.module.css';
import EmptyState from './EmptyState';
import MoneyText from './MoneyText';
import StatusBadge from './StatusBadge';
import styles from './BookingsTable.module.css';

interface Props {
  bookings: Booking[];
  /** Link target for a booking; it differs per role. */
  href: (pnr: string) => string;
  showCompany?: boolean;
}

export default function BookingsTable({ bookings, href, showCompany = false }: Props) {
  if (bookings.length === 0) {
    return (
      <EmptyState title="No bookings found" art={<NoTripsArt />}>
        <p>Nothing matches the current filters.</p>
      </EmptyState>
    );
  }
  return (
    <div className={ui.tableWrap}>
      <table className={ui.table}>
        <caption className={ui.srOnly}>Bookings</caption>
        <thead>
          <tr>
            <th scope="col">PNR</th>
            <th scope="col">Route</th>
            {showCompany && <th scope="col">Company</th>}
            <th scope="col">Status</th>
            <th scope="col">Channel</th>
            <th scope="col">Booked</th>
            <th scope="col" className={ui.numeric}>
              Total
            </th>
          </tr>
        </thead>
        <tbody>
          {bookings.map((b) => (
            <tr key={b.pnr}>
              <td data-label="PNR">
                <Link to={href(b.pnr)} className={styles.pnr}>
                  {b.pnr}
                </Link>
              </td>
              <td data-label="Route">{routeTitle(b.segments) || '–'}</td>
              {showCompany && <td data-label="Company">{b.corpCd ?? 'Consumer'}</td>}
              <td data-label="Status">
                <StatusBadge kind="booking" code={b.status} />
              </td>
              <td data-label="Channel">{CHANNEL[b.channel] ?? b.channel}</td>
              <td data-label="Booked">{formatDate(b.createdAt)}</td>
              <td data-label="Total" className={ui.numeric}>
                <MoneyText amount={b.totalAmount} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
