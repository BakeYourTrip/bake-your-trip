import { formatInr } from '../lib/format';
import styles from './MoneyText.module.css';

interface MoneyTextProps {
  amount: number | string;
  /** Round to whole rupees (used for fares). */
  whole?: boolean;
}

export default function MoneyText({ amount, whole = false }: MoneyTextProps) {
  return <span className={styles.money}>{formatInr(amount, { whole })}</span>;
}
