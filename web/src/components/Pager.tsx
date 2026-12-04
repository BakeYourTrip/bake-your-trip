import Icon from '../art/Icon';
import ui from '../styles/ui.module.css';
import styles from './Pager.module.css';

interface Props {
  page: number;
  size: number;
  total: number;
  onPage: (page: number) => void;
}

export default function Pager({ page, size, total, onPage }: Props) {
  if (total === 0) return null;
  const pages = Math.max(1, Math.ceil(total / size));
  const first = page * size + 1;
  const last = Math.min(total, (page + 1) * size);
  return (
    <nav className={styles.bar} aria-label="Pagination">
      <span className={ui.muted}>
        {first}–{last} of {total}
      </span>
      <span className={styles.buttons}>
        <button type="button" className={`${ui.btn} ${ui.secondary}`} disabled={page <= 0} onClick={() => onPage(page - 1)}>
          <Icon name="arrow-left" size={18} />
          Previous
        </button>
        <span aria-live="polite">
          Page {page + 1} of {pages}
        </span>
        <button type="button" className={`${ui.btn} ${ui.secondary}`} disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>
          Next
          <Icon name="arrow-right" size={18} />
        </button>
      </span>
    </nav>
  );
}
