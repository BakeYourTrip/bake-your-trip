import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { ApiError } from '../../api/client';
import { useBookings, useTravellerSearch } from '../../api/hooks';
import type { Traveller } from '../../api/types';
import Icon from '../../art/Icon';
import BookingFilters, { NO_FILTERS, type FilterValues } from '../../components/BookingFilters';
import BookingsTable from '../../components/BookingsTable';
import ErrorState from '../../components/ErrorState';
import Field from '../../components/Field';
import Pager from '../../components/Pager';
import { Loading, Skeleton } from '../../components/Skeleton';
import { fullName } from '../../lib/format';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';
import styles from './SupportSearch.module.css';

const COMPANIES = ['MRDN', 'CRST', 'VNTG', 'ARLA', 'ORBX', 'KSTL'];

export default function SupportSearch() {
  const navigate = useNavigate();
  const [pnr, setPnr] = useState('');
  const [email, setEmail] = useState('');
  const [emailQuery, setEmailQuery] = useState('');
  const [traveller, setTraveller] = useState<Traveller | null>(null);
  const [corpCd, setCorpCd] = useState('');
  const [filters, setFilters] = useState<FilterValues>(NO_FILTERS);
  const [page, setPage] = useState(0);
  usePageTitle('Support');

  const travellers = useTravellerSearch(emailQuery);
  const bookings = useBookings({ corpCd, paxId: traveller ? String(traveller.paxId) : '', ...filters }, page);

  function findPnr(event: FormEvent) {
    event.preventDefault();
    const value = pnr.trim().toUpperCase();
    if (value) navigate(`/support/bookings/${encodeURIComponent(value)}`);
  }

  function findTraveller(event: FormEvent) {
    event.preventDefault();
    setTraveller(null);
    setEmailQuery(email.trim());
  }

  const noMatch = travellers.isError && travellers.error instanceof ApiError && travellers.error.status === 404;

  return (
    <div className={ui.page}>
      <div className={ui.pageHead}>
        <h1>Support</h1>
        <p className={ui.muted}>Find a booking by PNR, a traveller by e-mail, or browse by company and date.</p>
      </div>

      <div className={styles.finders}>
        <form className={ui.card} onSubmit={findPnr} aria-label="Find a booking by PNR">
          <h2 className={ui.cardTitle}>
            <span className={ui.cardIcon}>
              <Icon name="ticket" size={20} />
            </span>
            Booking
          </h2>
          <Field label="PNR">
            {(props) => <input {...props} className={`${ui.input} ${styles.pnr}`} value={pnr} onChange={(e) => setPnr(e.target.value)} maxLength={6} autoComplete="off" />}
          </Field>
          <button type="submit" className={`${ui.btn} ${ui.primary}`} disabled={pnr.trim() === ''}>
            <Icon name="search" size={18} />
            Find booking
          </button>
        </form>

        <form className={ui.card} onSubmit={findTraveller} aria-label="Find a traveller by e-mail">
          <h2 className={ui.cardTitle}>
            <span className={ui.cardIcon}>
              <Icon name="user" size={20} />
            </span>
            Traveller
          </h2>
          <Field label="Traveller e-mail">
            {(props) => <input {...props} type="email" className={ui.input} value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="off" />}
          </Field>
          <button type="submit" className={`${ui.btn} ${ui.primary}`} disabled={email.trim() === ''}>
            <Icon name="search" size={18} />
            Find traveller
          </button>
        </form>
      </div>

      {emailQuery && (
        <section className={ui.card} aria-label="Travellers found">
          {travellers.isFetching && <Loading label="Searching travellers" />}
          {noMatch && <p>No traveller with that e-mail address.</p>}
          {travellers.isError && !noMatch && <ErrorState error={travellers.error} onRetry={() => travellers.refetch()} />}
          {travellers.data && travellers.data.length === 0 && <p>No traveller with that e-mail address.</p>}
          {travellers.data && travellers.data.length > 0 && (
            <ul className={styles.people}>
              {travellers.data.map((t) => (
                <li key={t.paxId}>
                  <span>
                    <strong>{fullName(t.firstName, t.lastName)}</strong>
                    <span className={ui.muted}>
                      {' '}
                      · {t.email} · {t.corpCd ?? 'Consumer'}
                    </span>
                  </span>
                  <button
                    type="button"
                    className={`${ui.btn} ${ui.secondary}`}
                    onClick={() => {
                      setTraveller(t);
                      setPage(0);
                    }}
                  >
                    Show bookings
                  </button>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}

      <section className={ui.card} aria-label="Browse bookings">
        <h2 className={ui.cardTitle}>
          <span className={ui.cardIcon}>
            <Icon name="sliders" size={20} />
          </span>
          Browse bookings
        </h2>
        <div className={ui.fieldGrid}>
          <Field label="Company">
            {(props) => (
              <select
                {...props}
                className={ui.input}
                value={corpCd}
                onChange={(e) => {
                  setCorpCd(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All companies</option>
                {COMPANIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            )}
          </Field>
        </div>
        {traveller && (
          <div className={ui.chips}>
            <button type="button" className={`${ui.chip} ${ui.chipOn}`} onClick={() => setTraveller(null)}>
              Traveller: {fullName(traveller.firstName, traveller.lastName)}
              <Icon name="close" size={14} />
              <span className={ui.srOnly}>Remove traveller filter</span>
            </button>
          </div>
        )}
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
          <BookingsTable bookings={bookings.data.items} href={(p) => `/support/bookings/${encodeURIComponent(p)}`} showCompany />
          <Pager page={bookings.data.page} size={bookings.data.size} total={bookings.data.total} onPage={setPage} />
        </>
      )}
    </div>
  );
}
