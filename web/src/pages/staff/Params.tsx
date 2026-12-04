import { useState } from 'react';
import { useAppParams, useSaveParam } from '../../api/hooks';
import type { AppParam } from '../../api/types';
import ErrorState from '../../components/ErrorState';
import { Loading, Skeleton } from '../../components/Skeleton';
import { formatDateTime } from '../../lib/format';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';
import styles from './Params.module.css';

function ParamRow({ param }: { param: AppParam }) {
  const [value, setValue] = useState(param.value ?? '');
  const save = useSaveParam();
  const changed = value !== (param.value ?? '');
  const inputId = `param-${param.name}`;

  return (
    <tr>
      <th scope="row" className={styles.name} data-label="Name">
        <label htmlFor={inputId}>{param.name}</label>
      </th>
      <td data-label="Value">
        <input id={inputId} className={ui.input} value={value} onChange={(e) => setValue(e.target.value)} />
        {save.isError && <ErrorState error={save.error} />}
      </td>
      <td data-label="Last changed">
        {param.updatedBy ?? '–'}
        {param.updatedAt && (
          <>
            <br />
            <span className={ui.muted}>{formatDateTime(param.updatedAt)}</span>
          </>
        )}
      </td>
      <td data-label="Save">
        <button
          type="button"
          className={`${ui.btn} ${ui.primary}`}
          disabled={!changed || save.isPending}
          aria-label={`Save ${param.name}`}
          onClick={() => save.mutate({ name: param.name, value })}
        >
          {save.isPending ? 'Saving' : 'Save'}
        </button>
        {save.isSuccess && !changed && (
          <span role="status" className={ui.muted}>
            {' '}
            Saved
          </span>
        )}
      </td>
    </tr>
  );
}

export default function Params() {
  const params = useAppParams();
  usePageTitle('Parameters');
  return (
    <div className={ui.page}>
      <div className={ui.pageHead}>
        <h1>Parameters</h1>
        <p className={ui.muted}>Settings the platform reads at run time, including the Ask-BYT mode.</p>
      </div>
      {params.isPending && (
        <Loading label="Loading parameters">
          <Skeleton height="12rem" radius="1.75rem" />
        </Loading>
      )}
      {params.isError && <ErrorState art error={params.error} onRetry={() => params.refetch()} />}
      {params.data && (
        <div className={ui.tableWrap}>
          <table className={ui.table}>
            <caption className={ui.srOnly}>Application parameters</caption>
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Value</th>
                <th scope="col">Last changed</th>
                <th scope="col">
                  <span className={ui.srOnly}>Save</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {params.data.map((p) => (
                <ParamRow key={`${p.name}:${p.value}:${p.updatedAt}`} param={p} />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
