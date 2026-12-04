import { ErrorArt } from '../art/Illustrations';
import Icon from '../art/Icon';
import { canRetry, errorMessage } from '../lib/errors';
import { cx } from '../lib/cx';
import ui from '../styles/ui.module.css';
import styles from './States.module.css';

interface ErrorStateProps {
  error: unknown;
  onRetry?: () => void;
  /** Show the illustration: use for a page that could not load rather than a form message. */
  art?: boolean;
}

export default function ErrorState({ error, onRetry, art = false }: ErrorStateProps) {
  const retry =
    onRetry && canRetry(error) ? (
      <button type="button" className={cx(ui.btn, ui.secondary)} onClick={onRetry}>
        <Icon name="refresh" size={18} />
        Try again
      </button>
    ) : null;

  if (art) {
    return (
      <div className={cx(styles.empty, styles.errorPage)} role="alert">
        <div className={styles.art}>
          <ErrorArt />
        </div>
        <p className={styles.message}>{errorMessage(error)}</p>
        {retry}
      </div>
    );
  }
  return (
    <div className={styles.error} role="alert">
      <Icon name="alert" size={20} className={styles.errorIcon} />
      <p className={styles.message}>{errorMessage(error)}</p>
      {retry}
    </div>
  );
}
