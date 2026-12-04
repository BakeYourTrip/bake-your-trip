import { PLANE_PATH } from './Icon';
import { useUid } from './useUid';
import styles from './Brand.module.css';

interface BrandMarkProps {
  size?: number;
  className?: string;
}

/** The BakeYourTrip badge: a plane climbing out of a freshly baked sun. */
export function BrandMark({ size = 36, className }: BrandMarkProps) {
  const uid = useUid('bm');
  return (
    <svg className={className} width={size} height={size} viewBox="0 0 40 40" aria-hidden="true" focusable="false">
      <defs>
        <linearGradient id={`${uid}-bg`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#ffd84a" />
          <stop offset="1" stopColor="#ffb800" />
        </linearGradient>
        <radialGradient id={`${uid}-sun`} cx="0.5" cy="0.3" r="0.8">
          <stop offset="0" stopColor="#ff9a52" />
          <stop offset="1" stopColor="#ef5a35" />
        </radialGradient>
        <clipPath id={`${uid}-clip`}>
          <rect width="40" height="40" rx="12" />
        </clipPath>
      </defs>
      <rect width="40" height="40" rx="12" fill={`url(#${uid}-bg)`} />
      <g clipPath={`url(#${uid}-clip)`}>
        <circle cx="20" cy="35" r="14.5" fill={`url(#${uid}-sun)`} />
        <path d="M5.5 34.2c4.5-2.3 9.5-3.4 14.5-3.4s10 1.1 14.5 3.4" fill="none" stroke="#fff" strokeOpacity="0.55" strokeWidth="1.3" strokeLinecap="round" />
        <path d="M-2 40V35.5c6 1 10 1.1 22 1.1s16-.1 22-1.1V40z" fill="#12263f" fillOpacity="0.14" />
      </g>
      <path d="M6.5 27.5c2.4-6.4 6.5-10 11.6-11.4" fill="none" stroke="#12263f" strokeWidth="1.6" strokeLinecap="round" strokeDasharray="0.1 3.4" />
      <g transform="translate(11.2 1.4) rotate(-34 12 12) scale(1.12)">
        <path d={PLANE_PATH} fill="#12263f" stroke="#12263f" strokeWidth="1" strokeLinejoin="round" />
      </g>
    </svg>
  );
}

interface BrandLogoProps {
  size?: number;
  /** Light wordmark for navy surfaces. */
  tone?: 'dark' | 'light';
  className?: string;
}

/** Mark and wordmark. The wordmark is real text so it scales and can be read by assistive technology. */
export function BrandLogo({ size = 36, tone = 'dark', className }: BrandLogoProps) {
  return (
    <span className={[styles.logo, tone === 'light' ? styles.light : '', className].filter(Boolean).join(' ')}>
      <BrandMark size={size} />
      <span className={styles.wordmark} style={{ fontSize: `${size * 0.62}px` }}>
        BakeYourTrip
      </span>
    </span>
  );
}
