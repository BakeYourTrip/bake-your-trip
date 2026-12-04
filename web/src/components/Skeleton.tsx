import type { CSSProperties, ReactNode } from 'react';
import { cx } from '../lib/cx';
import styles from './States.module.css';

/** A shimmering placeholder block. Decorative: pair it with a status message. */
export function Skeleton({ width, height = '1rem', radius, className }: { width?: string; height?: string; radius?: string; className?: string }) {
  const style: CSSProperties = { width, height, borderRadius: radius };
  return <span className={cx(styles.skeleton, className)} style={style} aria-hidden="true" />;
}

/** A status message for assistive technology with a visual placeholder next to it. */
export function Loading({ label, children }: { label: string; children?: ReactNode }) {
  return (
    <div aria-busy="true">
      <p role="status" className={styles.srOnly}>
        {label}
      </p>
      {children}
    </div>
  );
}
