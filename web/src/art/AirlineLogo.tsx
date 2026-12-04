import type { ReactNode } from 'react';
import { PLANE_PATH } from './Icon';
import { airlineMeta } from './airlines';
import { useUid } from './useUid';
import styles from './AirlineLogo.module.css';

/** White glyphs drawn on a 40 px tile in the airline's colour. */
function glyph(code: string, tile: string): ReactNode {
  switch (code) {
    case 'Z1': // Zephyr Air: a swept wing feather
      return (
        <>
          <path d="M8 29C10.5 16 21 8.5 33 9c-.6 9.5-8 19-19.5 21.5z" fill="#fff" />
          <path d="M11.5 28.5C18 22 24 16.5 29.5 12.5" fill="none" stroke={tile} strokeWidth="1.6" strokeLinecap="round" />
          <path d="M16.5 25.6l-5.4-.2M20.5 21.8l-6.2-1.6M24.2 18l-5.3-2.4" fill="none" stroke={tile} strokeWidth="1.3" strokeLinecap="round" />
          <path d="M8 31.5l5-2.4" stroke="#fff" strokeWidth="1.6" strokeLinecap="round" />
        </>
      );
    case 'Z2': // Sparrow Jet: a sparrow perched mid-flight
      return (
        <>
          <path d="M9 24.6L2.8 21.2l1.2 7.2 6.4-1.2z" fill="#fff" />
          <ellipse cx="19" cy="24.4" rx="10.8" ry="7" transform="rotate(-12 19 24.4)" fill="#fff" />
          <circle cx="27" cy="16.6" r="5.7" fill="#fff" />
          <path d="M31.8 15.2L37.4 17.4 31.8 19.6z" fill="#fff" />
          <circle cx="28.6" cy="15.8" r="1.2" fill={tile} />
          <path d="M12 25.4c3.8-4.2 8.4-4.8 12.4-1.2" fill="none" stroke={tile} strokeWidth="1.6" strokeLinecap="round" />
          <path d="M17 30.5v3.6M21.4 30.5v3.6" stroke="#fff" strokeWidth="1.5" strokeLinecap="round" />
        </>
      );
    case 'Z3': // Monsoon Airways: a rain cloud with a drop
      return (
        <>
          <path d="M13 24.5a5.2 5.2 0 0 1-.9-10.3 7.6 7.6 0 0 1 14.6-1.2 5.8 5.8 0 0 1 .8 11.5z" fill="#fff" />
          <path d="M20 27.4c-1.7 2.3-2.6 3.6-2.6 4.9a2.6 2.6 0 0 0 5.2 0c0-1.3-.9-2.6-2.6-4.9z" fill="#fff" />
          <path d="M12.6 28.2l-1.2 2.6M27.6 28.2l-1.2 2.6" stroke="#fff" strokeWidth="1.8" strokeLinecap="round" />
        </>
      );
    case 'Z4': // Himal Connect: a Himalayan peak
      return (
        <>
          <path d="M5 31L15.5 11.5 21 21.2l4-6L35 31z" fill="#fff" />
          <path d="M12.3 17.6l3.2-2.2 2.2 2.8 2-1.6 1.3 2.4" fill="none" stroke={tile} strokeWidth="1.5" strokeLinejoin="round" strokeLinecap="round" />
          <path d="M23 18.6l2-3 1.8 2.8" fill="none" stroke={tile} strokeWidth="1.4" strokeLinejoin="round" strokeLinecap="round" />
          <circle cx="29.5" cy="10.5" r="2.4" fill="#fff" fillOpacity="0.85" />
        </>
      );
    case 'Z5': // Coastline Air: waves under a low sun
      return (
        <>
          <path d="M11 20a9 9 0 0 1 18 0z" fill="#fff" />
          <path d="M6.5 25.5q3.4-3.6 6.8 0t6.8 0 6.8 0 6.8 0" fill="none" stroke="#fff" strokeWidth="2.4" strokeLinecap="round" />
          <path d="M6.5 31q3.4-3.6 6.8 0t6.8 0 6.8 0 6.8 0" fill="none" stroke="#fff" strokeOpacity="0.7" strokeWidth="2.4" strokeLinecap="round" />
        </>
      );
    default:
      return (
        <g transform="translate(7 7) scale(1.1)">
          <path d={PLANE_PATH} fill="#fff" />
        </g>
      );
  }
}

interface AirlineLogoProps {
  /** Airline code, for example Z1. */
  code: string;
  /** Name from the data, used when the code is not one of the five partners. */
  name?: string;
  variant?: 'mark' | 'full';
  /** Height of the mark in px. */
  size?: number;
  /** Light lockup for navy surfaces. */
  tone?: 'color' | 'light';
  /** Hide from assistive technology when the airline name is already written next to it. */
  decorative?: boolean;
  className?: string;
}

const WORDMARK: Record<string, string> = {
  Z1: styles.wmZ1,
  Z2: styles.wmZ2,
  Z3: styles.wmZ3,
  Z4: styles.wmZ4,
  Z5: styles.wmZ5,
};

export function AirlineMark({ code, name, size = 40, decorative = false, className }: Omit<AirlineLogoProps, 'variant' | 'tone'>) {
  const meta = airlineMeta(code, name);
  const uid = useUid('al');
  const a11y = decorative ? { 'aria-hidden': true as const } : { role: 'img', 'aria-label': meta.name };
  return (
    <svg className={className} width={size} height={size} viewBox="0 0 40 40" focusable="false" {...a11y}>
      <defs>
        <linearGradient id={`${uid}-sheen`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" stopOpacity="0.22" />
          <stop offset="0.6" stopColor="#fff" stopOpacity="0" />
          <stop offset="1" stopColor="#000" stopOpacity="0.16" />
        </linearGradient>
      </defs>
      <rect width="40" height="40" rx="11" fill={meta.color} />
      <rect width="40" height="40" rx="11" fill={`url(#${uid}-sheen)`} />
      {glyph(code, meta.color)}
    </svg>
  );
}

/** Fictional airline logo: a compact mark, or the mark with the airline name as a lockup. */
export default function AirlineLogo({ code, name, variant = 'mark', size = 40, tone = 'color', decorative = false, className }: AirlineLogoProps) {
  const meta = airlineMeta(code, name);
  if (variant === 'mark') {
    return <AirlineMark code={code} name={name} size={size} decorative={decorative} className={className} />;
  }
  const light = tone === 'light';
  return (
    <span className={[styles.lockup, light ? styles.light : '', className].filter(Boolean).join(' ')} style={{ ['--brand' as string]: meta.color }}>
      <AirlineMark code={code} name={name} size={size} decorative />
      <span className={[styles.wordmark, WORDMARK[code] ?? ''].join(' ')} style={{ fontSize: `${size * 0.5}px` }}>
        {meta.name}
      </span>
    </span>
  );
}
