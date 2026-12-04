import { useState, type FormEvent } from 'react';
import { BOOKING_STATUS } from '../lib/codes';
import ui from '../styles/ui.module.css';
import Field from './Field';

export interface FilterValues {
  status: string;
  fromDate: string;
  toDate: string;
}

export const NO_FILTERS: FilterValues = { status: '', fromDate: '', toDate: '' };

interface Props {
  value: FilterValues;
  onApply: (value: FilterValues) => void;
}

export default function BookingFilters({ value, onApply }: Props) {
  const [draft, setDraft] = useState(value);

  function submit(event: FormEvent) {
    event.preventDefault();
    onApply(draft);
  }

  return (
    <form className={ui.stack} onSubmit={submit} aria-label="Filter bookings">
      <div className={ui.fieldGrid}>
        <Field label="Status">
          {(props) => (
            <select {...props} className={ui.input} value={draft.status} onChange={(e) => setDraft({ ...draft, status: e.target.value })}>
              <option value="">All statuses</option>
              {Object.entries(BOOKING_STATUS).map(([code, info]) => (
                <option key={code} value={code}>
                  {info.label} ({code})
                </option>
              ))}
            </select>
          )}
        </Field>
        <Field label="Booked from">
          {(props) => <input {...props} type="date" className={ui.input} value={draft.fromDate} onChange={(e) => setDraft({ ...draft, fromDate: e.target.value })} />}
        </Field>
        <Field label="Booked to">
          {(props) => <input {...props} type="date" className={ui.input} value={draft.toDate} onChange={(e) => setDraft({ ...draft, toDate: e.target.value })} />}
        </Field>
      </div>
      <div className={ui.row}>
        <button type="submit" className={`${ui.btn} ${ui.primary}`}>
          Apply filters
        </button>
        <button
          type="button"
          className={`${ui.btn} ${ui.secondary}`}
          onClick={() => {
            setDraft(NO_FILTERS);
            onApply(NO_FILTERS);
          }}
        >
          Clear
        </button>
      </div>
    </form>
  );
}
