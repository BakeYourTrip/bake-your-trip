import { useState } from 'react';
import { useRefundDecision, useRefunds } from '../../api/hooks';
import type { Refund } from '../../api/types';
import Icon from '../../art/Icon';
import EmptyState from '../../components/EmptyState';
import ErrorState from '../../components/ErrorState';
import Field from '../../components/Field';
import MoneyText from '../../components/MoneyText';
import Pager from '../../components/Pager';
import { Loading, Skeleton } from '../../components/Skeleton';
import StatusBadge from '../../components/StatusBadge';
import { REFUND_REASON, REFUND_STATUS } from '../../lib/codes';
import { formatDateTime } from '../../lib/format';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';
import styles from './RefundQueue.module.css';

function segments(r: Refund): string {
  return Array.isArray(r.segIds) ? r.segIds.join(', ') : String(r.segIds);
}

export default function RefundQueue() {
  const [status, setStatus] = useState('P');
  const [page, setPage] = useState(0);
  const refunds = useRefunds(status, page);
  const decide = useRefundDecision();
  const [working, setWorking] = useState<string | null>(null);
  usePageTitle('Refund queue');

  function act(rfndRef: string, decision: 'approve' | 'reject') {
    setWorking(rfndRef);
    decide.mutate({ rfndRef, decision }, { onSettled: () => setWorking(null) });
  }

  return (
    <div className={ui.page}>
      <div className={ui.pageHead}>
        <h1>Refund queue</h1>
        <p className={ui.muted}>Refund requests waiting for a decision.</p>
      </div>

      <section className={ui.card} aria-label="Filter refunds">
        <div className={styles.filter}>
          <Field label="Show refunds that are">
            {(props) => (
              <select
                {...props}
                className={ui.input}
                value={status}
                onChange={(e) => {
                  setStatus(e.target.value);
                  setPage(0);
                }}
              >
                {Object.entries(REFUND_STATUS).map(([code, info]) => (
                  <option key={code} value={code}>
                    {info.label} ({code})
                  </option>
                ))}
              </select>
            )}
          </Field>
        </div>
      </section>

      {decide.isError && <ErrorState error={decide.error} />}

      {refunds.isPending && (
        <Loading label="Loading refunds">
          <Skeleton height="14rem" radius="1.75rem" />
        </Loading>
      )}
      {refunds.isError && <ErrorState art error={refunds.error} onRetry={() => refunds.refetch()} />}
      {refunds.data && refunds.data.items.length === 0 && (
        <EmptyState title="Nothing in this queue">
          <p>No refund requests have this status.</p>
        </EmptyState>
      )}
      {refunds.data && refunds.data.items.length > 0 && (
        <>
          <div className={ui.tableWrap}>
            <table className={ui.table}>
              <caption className={ui.srOnly}>Refund requests</caption>
              <thead>
                <tr>
                  <th scope="col">Refund</th>
                  <th scope="col">PNR</th>
                  <th scope="col">Company</th>
                  <th scope="col">Segments</th>
                  <th scope="col">Reason</th>
                  <th scope="col" className={ui.numeric}>
                    Refund amount
                  </th>
                  <th scope="col" className={ui.numeric}>
                    Penalty
                  </th>
                  <th scope="col">Requested</th>
                  <th scope="col">Status</th>
                  <th scope="col">Decision</th>
                </tr>
              </thead>
              <tbody>
                {refunds.data.items.map((r) => (
                  <tr key={r.rfndRef}>
                    <td data-label="Refund" className={styles.code}>
                      {r.rfndRef}
                    </td>
                    <td data-label="PNR" className={styles.code}>
                      {r.pnr}
                    </td>
                    <td data-label="Company">{r.corpCd ?? 'Consumer'}</td>
                    <td data-label="Segments">{segments(r)}</td>
                    <td data-label="Reason">{REFUND_REASON[r.reason] ?? r.reason}</td>
                    <td data-label="Refund amount" className={ui.numeric}>
                      <MoneyText amount={r.requestedAmount} />
                    </td>
                    <td data-label="Penalty" className={ui.numeric}>
                      <MoneyText amount={r.penaltyAmount} />
                    </td>
                    <td data-label="Requested">
                      {formatDateTime(r.requestedAt)}
                      <br />
                      <span className={ui.muted}>by {r.requestedBy}</span>
                    </td>
                    <td data-label="Status">
                      <StatusBadge kind="refund" code={r.status} />
                    </td>
                    <td data-label="Decision">
                      {r.status === 'P' ? (
                        <span className={ui.row}>
                          <button
                            type="button"
                            className={`${ui.btn} ${ui.primary}`}
                            disabled={working === r.rfndRef}
                            aria-label={`Approve refund ${r.rfndRef}`}
                            onClick={() => act(r.rfndRef, 'approve')}
                          >
                            <Icon name="check" size={18} strokeWidth={2.4} />
                            Approve
                          </button>
                          <button
                            type="button"
                            className={`${ui.btn} ${ui.dangerOutline}`}
                            disabled={working === r.rfndRef}
                            aria-label={`Reject refund ${r.rfndRef}`}
                            onClick={() => act(r.rfndRef, 'reject')}
                          >
                            <Icon name="close" size={18} strokeWidth={2.4} />
                            Reject
                          </button>
                        </span>
                      ) : (
                        <span className={ui.muted}>No decision needed</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pager page={refunds.data.page} size={refunds.data.size} total={refunds.data.total} onPage={setPage} />
        </>
      )}
    </div>
  );
}
