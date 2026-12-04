import type { ReactNode, SVGProps } from 'react';

/** One hand-drawn set on a 24 px grid: round caps, 1.75 stroke, no fills unless noted. */
export const PLANE_PATH = 'M22 12l-2.5-1.2-5-.3L10 4H8l2.2 6.6L6 10.8 4.2 8.8H2.5L3.6 12l-1.1 3.2h1.7L6 13.2l4.2.2L8 20h2l4.5-6.5 5 -.3z';

const PATHS: Record<string, ReactNode> = {
  plane: <path d={PLANE_PATH} />,
  takeoff: (
    <>
      <path d="M3 20.5h18" />
      <g transform="translate(3.2 -3.4) rotate(-24 12 12) scale(.8)">
        <path d={PLANE_PATH} />
      </g>
    </>
  ),
  landing: (
    <>
      <path d="M3 20.5h18" />
      <g transform="translate(2.4 -4.6) rotate(24 12 12) scale(.8)">
        <path d={PLANE_PATH} />
      </g>
    </>
  ),
  calendar: (
    <>
      <rect x="3" y="4.5" width="18" height="16" rx="3.5" />
      <path d="M3 9.5h18M8 2.5v4M16 2.5v4" />
      <path d="M8 13.5h.01M12 13.5h.01M16 13.5h.01M8 17h.01M12 17h.01" strokeWidth="2.2" />
    </>
  ),
  user: (
    <>
      <circle cx="12" cy="8" r="4" />
      <path d="M4.5 20c0-3.9 3.4-6 7.5-6s7.5 2.1 7.5 6" />
    </>
  ),
  users: (
    <>
      <circle cx="9" cy="8.5" r="3.4" />
      <path d="M2.5 19.5c0-3.3 2.8-5 6.5-5s6.5 1.7 6.5 5" />
      <path d="M15.6 5.6a3 3 0 0 1 0 5.8M18 14.7c2.2.5 3.5 2 3.5 4.3" />
    </>
  ),
  swap: <path d="M4 8h15m-3.5-3.5L19 8l-3.5 3.5M20 16H5m3.5-3.5L5 16l3.5 3.5" />,
  search: (
    <>
      <circle cx="11" cy="11" r="6.5" />
      <path d="M16 16l4.5 4.5" />
    </>
  ),
  shield: (
    <>
      <path d="M12 3l7.5 3v5.5c0 4.7-3.2 8.3-7.5 9.5-4.3-1.2-7.5-4.8-7.5-9.5V6z" />
      <path d="M8.7 12l2.3 2.3 4.3-4.6" />
    </>
  ),
  refund: (
    <>
      <path d="M4 12a8 8 0 1 0 2.4-5.7" />
      <path d="M4 4.2v4.3h4.3" />
      <path d="M9.8 9.2h4.6M9.8 11.6h4.6M10.4 9.2c2.9 0 2.9 4.2 0 4.2l3.4 2.6" />
    </>
  ),
  clock: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3.2 2" />
    </>
  ),
  luggage: (
    <>
      <rect x="5.5" y="7.5" width="13" height="12.5" rx="3" />
      <path d="M9.5 7.5V5a1.5 1.5 0 0 1 1.5-1.5h2A1.5 1.5 0 0 1 14.5 5v2.5M9 11v5.5M15 11v5.5M8.5 20v1.3M15.5 20v1.3" />
    </>
  ),
  seat: (
    <>
      <path d="M8.3 3.8l1.4 9.2h6.8a2.4 2.4 0 0 1 2.4 2.4V17H9.6a2.2 2.2 0 0 1-2.2-1.9z" />
      <path d="M7 21h12" />
    </>
  ),
  ticket: (
    <>
      <path d="M3 8.5A2.5 2.5 0 0 1 5.5 6h13A2.5 2.5 0 0 1 21 8.5V10a2 2 0 0 0 0 4v1.5a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 15.5V14a2 2 0 0 0 0-4z" />
      <path d="M14.5 6.5v2M14.5 11v2M14.5 15.5v2" />
    </>
  ),
  check: <path d="M5 12.6l4.4 4.4L19 7.4" />,
  alert: (
    <>
      <path d="M12 3.6l9.4 16.4H2.6z" />
      <path d="M12 10v4.4M12 17.2h.01" strokeWidth="2.2" />
    </>
  ),
  info: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 11v5.4M12 7.8h.01" strokeWidth="2.2" />
    </>
  ),
  'arrow-right': <path d="M4 12h16m-6-6l6 6-6 6" />,
  'arrow-left': <path d="M20 12H4m6-6l-6 6 6 6" />,
  'chevron-down': <path d="M6 9.5l6 6 6-6" />,
  'chevron-right': <path d="M9.5 6l6 6-6 6" />,
  menu: <path d="M4 7h16M4 12h16M4 17h16" />,
  close: <path d="M6 6l12 12M18 6L6 18" />,
  chat: (
    <>
      <path d="M4 6.5A2.5 2.5 0 0 1 6.5 4h11A2.5 2.5 0 0 1 20 6.5v7a2.5 2.5 0 0 1-2.5 2.5H10l-4 4v-4h.5A2.5 2.5 0 0 1 4 13.5z" />
      <path d="M8.5 10h.01M12 10h.01M15.5 10h.01" strokeWidth="2.2" />
    </>
  ),
  briefcase: (
    <>
      <rect x="3" y="7.5" width="18" height="12" rx="3" />
      <path d="M9 7.5V6a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v1.5M3 12.8h18M10.5 12.8v1.7h3v-1.7" />
    </>
  ),
  building: (
    <>
      <rect x="5" y="3.5" width="14" height="17" rx="2.2" />
      <path d="M9 8h2M13 8h2M9 12h2M13 12h2M10.5 20.5v-3.5h3v3.5" />
    </>
  ),
  pin: (
    <>
      <path d="M12 21s6.5-5.7 6.5-11A6.5 6.5 0 0 0 5.5 10c0 5.3 6.5 11 6.5 11z" />
      <circle cx="12" cy="10" r="2.4" />
    </>
  ),
  receipt: (
    <>
      <path d="M6 3.5h12v17l-2.1-1.5-1.95 1.5-1.95-1.5-1.95 1.5L6 19z" />
      <path d="M9.2 8.5h5.6M9.2 12h5.6M9.2 15.5h3" />
    </>
  ),
  star: <path d="M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.9l-5.2 2.8 1-5.9L3.5 9.7l5.9-.8z" />,
  phone: <path d="M6.5 3.5h3l1.5 4-2 1.3a11 11 0 0 0 5.2 5.2l1.3-2 4 1.5v3a2 2 0 0 1-2.2 2A15.5 15.5 0 0 1 4.5 5.7a2 2 0 0 1 2-2.2z" />,
  mail: (
    <>
      <rect x="3" y="5.5" width="18" height="13" rx="3" />
      <path d="M3.8 7.6l8.2 6 8.2-6" />
    </>
  ),
  lock: (
    <>
      <rect x="5" y="10.5" width="14" height="10" rx="3" />
      <path d="M8 10.5V8a4 4 0 0 1 8 0v2.5M12 14.8v2" />
    </>
  ),
  sparkle: (
    <>
      <path d="M11 3.5l1.9 5.6 5.6 1.9-5.6 1.9L11 18.5l-1.9-5.6L3.5 11l5.6-1.9z" />
      <path d="M19 15.5v4M17 17.5h4" />
    </>
  ),
  card: (
    <>
      <rect x="2.5" y="5" width="19" height="14" rx="3" />
      <path d="M2.5 9.5h19M6.5 15h4" />
    </>
  ),
  qr: (
    <>
      <rect x="4" y="4" width="6" height="6" rx="1.3" />
      <rect x="14" y="4" width="6" height="6" rx="1.3" />
      <rect x="4" y="14" width="6" height="6" rx="1.3" />
      <path d="M14 14h2.6v2.6H14zM19 14v.01M14 19.5h2.6M19.5 17v3.5M17.8 19.5h.01" />
    </>
  ),
  bank: (
    <>
      <path d="M3 9.5L12 4l9 5.5zM6.5 12.5v4.5M10 12.5v4.5M14 12.5v4.5M17.5 12.5v4.5M4 20h16" />
    </>
  ),
  logout: <path d="M10 4H6.5A2.5 2.5 0 0 0 4 6.5v11A2.5 2.5 0 0 0 6.5 20H10M15 8l4 4-4 4M19 12H9.5" />,
  plus: <path d="M12 5v14M5 12h14" />,
  minus: <path d="M5 12h14" />,
  sliders: (
    <>
      <path d="M4 7h9M19 7h1M4 17h1M11 17h9" />
      <circle cx="16" cy="7" r="2.4" />
      <circle cx="8" cy="17" r="2.4" />
    </>
  ),
  route: (
    <>
      <circle cx="5.5" cy="18" r="2.3" />
      <circle cx="18.5" cy="6" r="2.3" />
      <path d="M8 18h6a3 3 0 0 0 0-6h-3a3 3 0 0 1 0-6h5" />
    </>
  ),
  refresh: <path d="M20 11a8 8 0 0 0-14.5-3.5L4 9M4 4v5h5M4 13a8 8 0 0 0 14.5 3.5L20 15M20 20v-5h-5" />,
  globe: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M3 12h18M12 3c3 2.7 3 15.3 0 18M12 3c-3 2.7-3 15.3 0 18" />
    </>
  ),
  headset: (
    <>
      <path d="M4.5 14v-2a7.5 7.5 0 0 1 15 0v2" />
      <rect x="3" y="13" width="4" height="6" rx="2" />
      <rect x="17" y="13" width="4" height="6" rx="2" />
      <path d="M19 19c0 1.6-2 2.5-5 2.5" />
    </>
  ),
  list: <path d="M9 6.5h11M9 12h11M9 17.5h11M4.5 6.5h.01M4.5 12h.01M4.5 17.5h.01" strokeWidth="2.2" />,
};

export type IconName = keyof typeof PATHS;

export const ICON_NAMES = Object.keys(PATHS) as IconName[];

interface IconProps extends Omit<SVGProps<SVGSVGElement>, 'name'> {
  name: IconName;
  size?: number;
  /** Accessible name. Without it the icon is decorative and hidden from assistive technology. */
  title?: string;
}

export default function Icon({ name, size = 20, title, strokeWidth = 1.75, ...rest }: IconProps) {
  const label = title ? { role: 'img', 'aria-label': title } : { 'aria-hidden': true as const };
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={strokeWidth}
      strokeLinecap="round"
      strokeLinejoin="round"
      focusable="false"
      {...label}
      {...rest}
    >
      {PATHS[name] ?? PATHS.info}
    </svg>
  );
}
