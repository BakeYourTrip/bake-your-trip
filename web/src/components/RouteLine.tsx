import type { ReactNode } from 'react';
import Icon from '../art/Icon';
import { cx } from '../lib/cx';
import styles from './RouteLine.module.css';

interface RouteLineProps {
  /** Text above the line, for example the duration. */
  above?: ReactNode;
  /** Text below the line, for example Non-stop. */
  below?: ReactNode;
  tone?: 'light' | 'dark';
  className?: string;
}

/** A drawn route: a dot, a dashed line with a plane on it, and a dot. */
export default function RouteLine({ above, below, tone = 'light', className }: RouteLineProps) {
  return (
    <div className={cx(styles.route, tone === 'dark' && styles.dark, className)}>
      {above != null && <span className={styles.above}>{above}</span>}
      <span className={styles.track} aria-hidden="true">
        <i className={styles.dot} />
        <i className={styles.dash} />
        <Icon name="plane" size={20} className={styles.plane} strokeWidth={1.6} />
        <i className={styles.dash} />
        <i className={cx(styles.dot, styles.dotEnd)} />
      </span>
      {below != null && <span className={styles.below}>{below}</span>}
    </div>
  );
}
