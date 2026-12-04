import type { ReactNode } from 'react';
import { EmptyArt } from '../art/Illustrations';
import styles from './States.module.css';

interface EmptyStateProps {
  title: string;
  /** Illustration; a quiet route picture by default. */
  art?: ReactNode;
  children?: ReactNode;
}

export default function EmptyState({ title, art, children }: EmptyStateProps) {
  return (
    <div className={styles.empty}>
      <div className={styles.art}>{art ?? <EmptyArt />}</div>
      <h2 className={styles.title}>{title}</h2>
      {children && <div className={styles.body}>{children}</div>}
    </div>
  );
}
