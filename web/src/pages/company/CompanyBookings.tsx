import { useState } from 'react';
import { useBookings } from '../../api/hooks';
import { useAuth } from '../../auth/AuthContext';
import EmptyState from '../../components/EmptyState';
import BookingFilters, { NO_FILTERS, type FilterValues } from '../../components/BookingFilters';
import BookingsTable from '../../components/BookingsTable';
import ErrorState from '../../components/ErrorState';
import Pager from '../../components/Pager';
import { Loading, Skeleton } from '../../components/Skeleton';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';

export default function CompanyBookings() {
  const { identity } = useAuth();
  const corpCd = identity?.corpCd ?? '';
  const [filters, setFilters] = useState<FilterValues>(NO_FILTERS);
  const [page, setPage] = useState(0);
  const bookings = useBookings({ corpCd, ...filters }, page, 20, corpCd !== '');
  usePageTitle('Company bookings');

  if (corpCd === '') {
    return (
      <div className={ui.page}>
        <EmptyState title="No company on your account">
          <p>Your account is not linked to a company, so there are no company bookings to show.</p>
        </EmptyState>
      </div>
    );
  }

  return (
    <div className={ui.page}>
      <div className={ui.pageHead}>
        <h1>Company bookings</h1>
        <p className={ui.muted}>All bookings for {corpCd}</p>
      </div>
      <section className={ui.card} aria-label="Filters">
        <BookingFilters
          value={filters}
          onApply={(next) => {
            setFilters(next);
            setPage(0);
          }}
        />
      </section>
      {bookings.isPending && (
        <Loading label="Loading bookings">
          <Skeleton height="14rem" radius="1.75rem" />
        </Loading>
      )}
      {bookings.isError && <ErrorState art error={bookings.error} onRetry={() => bookings.refetch()} />}
      {bookings.data && (
        <>
          <BookingsTable bookings={bookings.data.items} href={(pnr) => `/trips/${encodeURIComponent(pnr)}`} />
          <Pager page={bookings.data.page} size={bookings.data.size} total={bookings.data.total} onPage={setPage} />
        </>
      )}
    </div>
  );
}
