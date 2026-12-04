import { useUid } from './useUid';
import styles from './Mascot.module.css';

interface MascotProps {
  size?: number;
  /** Looks busy while a reply is on its way. */
  typing?: boolean;
  className?: string;
}

/** The helper in the Ask BYT chat: a round-faced little co-pilot with a visor and a tail-fin antenna. */
export default function Mascot({ size = 56, typing = false, className }: MascotProps) {
  const uid = useUid('mc');
  return (
    <svg className={[styles.mascot, typing ? styles.typing : '', className].filter(Boolean).join(' ')} width={size} height={size} viewBox="0 0 64 64" aria-hidden="true" focusable="false">
      <defs>
        <linearGradient id={`${uid}-head`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#ffd84a" />
          <stop offset="1" stopColor="#ffb800" />
        </linearGradient>
        <linearGradient id={`${uid}-visor`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#27466d" />
          <stop offset="1" stopColor="#12263f" />
        </linearGradient>
      </defs>
      <g className={styles.antenna}>
        <path d="M32 15V8" stroke="#12263f" strokeWidth="2.4" strokeLinecap="round" />
        <circle cx="32" cy="6" r="3.4" fill="#ff7a59" />
      </g>
      <circle cx="7.5" cy="35" r="4.6" fill="#1fa6a0" />
      <circle cx="56.5" cy="35" r="4.6" fill="#1fa6a0" />
      <rect x="9" y="14" width="46" height="42" rx="19" fill={`url(#${uid}-head)`} />
      <path d="M16 22c4-5 10-7 16-7" fill="none" stroke="#fff" strokeOpacity="0.55" strokeWidth="2.6" strokeLinecap="round" />
      <rect x="14.5" y="23" width="35" height="25" rx="12.5" fill={`url(#${uid}-visor)`} />
      <g className={styles.eyes}>
        <ellipse cx="25.5" cy="34" rx="3.3" ry="3.6" fill="#fff" />
        <ellipse cx="38.5" cy="34" rx="3.3" ry="3.6" fill="#fff" />
        <circle cx="26.3" cy="33.2" r="1.2" fill="#12263f" />
        <circle cx="39.3" cy="33.2" r="1.2" fill="#12263f" />
      </g>
      {typing ? (
        <g fill="#ffc20e">
          <circle className={styles.dot1} cx="27" cy="42.4" r="1.7" />
          <circle className={styles.dot2} cx="32" cy="42.4" r="1.7" />
          <circle className={styles.dot3} cx="37" cy="42.4" r="1.7" />
        </g>
      ) : (
        <path d="M27.5 41.4c2.6 2.6 6.4 2.6 9 0" fill="none" stroke="#ffc20e" strokeWidth="2" strokeLinecap="round" />
      )}
      <circle cx="19.5" cy="42" r="2.2" fill="#ff7a59" opacity="0.55" />
      <circle cx="44.5" cy="42" r="2.2" fill="#ff7a59" opacity="0.55" />
    </svg>
  );
}
