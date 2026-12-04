import type { ReactNode } from 'react';
import { Cloud } from './scenePieces';
import { seeded, useUid } from './useUid';
import styles from './HeroScene.module.css';

export type HeroVariant = 'dawn' | 'dusk' | 'night';

interface Look {
  sky: Array<[number, string]>;
  sun: { x: number; y: number; r: number; core: string; glow: string };
  moon?: boolean;
  stars: number;
  cloud: { fill: string; shade: string; opacity: number };
  farRange: [string, string];
  nearRange: [string, string];
  snow: string;
  skylineBack: string;
  skylineFront: string;
  window: string;
  ground: [string, string];
  terminal: string;
}

const LOOKS: Record<HeroVariant, Look> = {
  dawn: {
    sky: [[0, '#0f2a4d'], [0.28, '#2a66a8'], [0.46, '#7ab6e0'], [0.64, '#ffd6b4'], [1, '#ff9d86']],
    sun: { x: 1010, y: 430, r: 64, core: '#fff2c6', glow: '#ffc27d' },
    stars: 36,
    cloud: { fill: '#fff6ee', shade: '#f3b9a6', opacity: 0.92 },
    farRange: ['#a9b9e0', '#e1c6d6'],
    nearRange: ['#5f7bb0', '#8a7aa8'],
    snow: '#ffffff',
    skylineBack: '#2f4f7c',
    skylineFront: '#1b3556',
    window: '#ffd66b',
    ground: ['#142a47', '#0c1a2d'],
    terminal: '#23426b',
  },
  dusk: {
    sky: [[0, '#141f45'], [0.38, '#4a3f86'], [0.66, '#d8678a'], [0.86, '#ff9f78'], [1, '#ffc27f']],
    sun: { x: 1010, y: 440, r: 60, core: '#ffe9b0', glow: '#ff9a62' },
    stars: 46,
    cloud: { fill: '#ffc9bd', shade: '#c9689a', opacity: 0.85 },
    farRange: ['#8e72b8', '#d89bb0'],
    nearRange: ['#4a4684', '#74598f'],
    snow: '#ffd9d0',
    skylineBack: '#35305f',
    skylineFront: '#211c43',
    window: '#ffd66b',
    ground: ['#1a1636', '#0f0c24'],
    terminal: '#2c2755',
  },
  night: {
    sky: [[0, '#060d1b'], [0.4, '#0c203c'], [0.7, '#17406a'], [1, '#2a6a8c']],
    sun: { x: 1060, y: 190, r: 40, core: '#f4f1dc', glow: '#9ec9e8' },
    moon: true,
    stars: 90,
    cloud: { fill: '#7d99bd', shade: '#3c5b85', opacity: 0.5 },
    farRange: ['#27456f', '#3a5f88'],
    nearRange: ['#16304f', '#21436a'],
    snow: '#9fb8d6',
    skylineBack: '#14294a',
    skylineFront: '#0b1a30',
    window: '#ffd66b',
    ground: ['#0b1a30', '#06101f'],
    terminal: '#12284a',
  },
};

function makeClouds(seed: number, n: number, yMin: number, yMax: number, sMin: number, sMax: number) {
  const rnd = seeded(seed);
  return Array.from({ length: n }, (_, i) => ({
    x: (1600 / n) * i + rnd() * (1600 / n) * 0.6,
    y: yMin + rnd() * (yMax - yMin),
    s: sMin + rnd() * (sMax - sMin),
    sy: 0.75 + rnd() * 0.45,
    flip: rnd() > 0.5 ? -1 : 1,
  }));
}

const FAR_CLOUDS = makeClouds(11, 7, 110, 290, 2.2, 4);
const MID_CLOUDS = makeClouds(23, 6, 290, 410, 2.8, 4.6);
const NEAR_CLOUDS = makeClouds(37, 4, 370, 450, 8, 12).map((c) => ({ ...c, sy: 0.28 }));

function ridge(seed: number, baseY: number, amp: number, step: number): Array<[number, number]> {
  const rnd = seeded(seed);
  const pts: Array<[number, number]> = [];
  for (let x = -step; x <= 1600 + step; x += step) {
    const peak = Math.sin((x / 1600) * Math.PI * 2.2 + seed) * 0.5 + 0.5;
    // Keep a low valley where the sun rises.
    const valley = 1 - 0.72 * Math.exp(-(((x - 1010) / 190) ** 2));
    pts.push([x, baseY - amp * valley * (0.25 + 0.55 * peak + 0.35 * rnd())]);
  }
  return pts;
}

function ridgePath(pts: Array<[number, number]>, bottom: number): string {
  return `M${pts[0][0]} ${bottom}${pts.map(([x, y]) => `L${x} ${y.toFixed(1)}`).join('')}L${pts[pts.length - 1][0]} ${bottom}z`;
}

const BACK_RIDGE = ridge(3, 540, 260, 90);
const FRONT_RIDGE = ridge(7, 570, 150, 70);

function snowCaps(pts: Array<[number, number]>, color: string, minHeight: number): ReactNode[] {
  const caps: ReactNode[] = [];
  for (let i = 1; i < pts.length - 1; i += 1) {
    const [x, y] = pts[i];
    if (y < pts[i - 1][1] && y < pts[i + 1][1] && y < minHeight) {
      caps.push(
        <path
          key={i}
          d={`M${x} ${y}L${x - 30} ${y + 36}L${x - 14} ${y + 28}L${x - 4} ${y + 42}L${x + 8} ${y + 28}L${x + 20} ${y + 40}L${x + 30} ${y + 34}z`}
          fill={color}
          opacity="0.9"
        />,
      );
    }
  }
  return caps;
}

function buildings(seed: number, baseY: number, minH: number, maxH: number, from = 0, to = 1600): Array<{ x: number; w: number; h: number }> {
  const rnd = seeded(seed);
  const list: Array<{ x: number; w: number; h: number }> = [];
  let x = from;
  while (x < to) {
    const w = 34 + rnd() * 54;
    list.push({ x, w, h: minH + rnd() * (maxH - minH) });
    x += w + rnd() * 8;
  }
  return list.map((b) => ({ ...b, h: Math.min(b.h, baseY - 40) }));
}

const BACK_BUILDINGS = buildings(5, 610, 60, 170);
const FRONT_BUILDINGS = buildings(9, 610, 40, 120, 0, 420).concat(buildings(13, 610, 40, 140, 1200, 1600));

interface HeroSceneProps {
  variant?: HeroVariant;
  /** Show the jet and contrail. */
  plane?: boolean;
  className?: string;
}

/** A wide layered airport-at-dawn illustration. Fills its box and crops from the centre on narrow screens. */
export default function HeroScene({ variant = 'dawn', plane = true, className }: HeroSceneProps) {
  const uid = useUid('hs');
  const look = LOOKS[variant];
  const rnd = seeded(101);
  const stars = Array.from({ length: look.stars }, (_, i) => ({ x: rnd() * 1600, y: rnd() * 300, r: 0.8 + rnd() * 1.7, o: 0.25 + rnd() * 0.6, i }));
  const winRnd = seeded(55);
  const terminalWindows = Array.from({ length: 52 }, (_, i) => ({ x: 452 + i * 14, lit: winRnd() > 0.28 }));

  const cloudLayer = (list: typeof FAR_CLOUDS, o: number, shade = true) =>
    [0, 1600].map((offset) => (
      <g key={offset} transform={`translate(${offset} 0)`}>
        {list.map((c, i) => (
          <g key={i} transform={`translate(${c.x.toFixed(0)} ${c.y.toFixed(0)}) scale(${c.s * c.flip} ${c.s * c.sy})`}>
            <Cloud x={0} y={0} o={o * look.cloud.opacity} fill={look.cloud.fill} shade={shade ? look.cloud.shade : undefined} />
          </g>
        ))}
      </g>
    ));

  return (
    <svg className={[styles.scene, className].filter(Boolean).join(' ')} viewBox="0 0 1600 700" preserveAspectRatio="xMidYMax slice" aria-hidden="true" focusable="false">
      <defs>
        <linearGradient id={`${uid}-sky`} x1="0" y1="0" x2="0" y2="1">
          {look.sky.map(([o, c]) => (
            <stop key={o} offset={o} stopColor={c} />
          ))}
        </linearGradient>
        <radialGradient id={`${uid}-glow`}>
          <stop offset="0" stopColor={look.sun.glow} stopOpacity="0.85" />
          <stop offset="0.4" stopColor={look.sun.glow} stopOpacity="0.28" />
          <stop offset="1" stopColor={look.sun.glow} stopOpacity="0" />
        </radialGradient>
        <linearGradient id={`${uid}-far`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={look.farRange[0]} />
          <stop offset="1" stopColor={look.farRange[1]} />
        </linearGradient>
        <linearGradient id={`${uid}-near`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={look.nearRange[0]} />
          <stop offset="1" stopColor={look.nearRange[1]} />
        </linearGradient>
        <linearGradient id={`${uid}-ground`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={look.ground[0]} />
          <stop offset="1" stopColor={look.ground[1]} />
        </linearGradient>
        <linearGradient id={`${uid}-mist`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={look.sky[look.sky.length - 2][1]} stopOpacity="0" />
          <stop offset="1" stopColor={look.sky[look.sky.length - 1][1]} stopOpacity="0.55" />
        </linearGradient>
        <linearGradient id={`${uid}-trail`} gradientUnits="userSpaceOnUse" x1="860" y1="258" x2="420" y2="440">
          <stop offset="0" stopColor="#fff" stopOpacity="0.9" />
          <stop offset="0.6" stopColor="#fff" stopOpacity="0.28" />
          <stop offset="1" stopColor="#fff" stopOpacity="0" />
        </linearGradient>
        <linearGradient id={`${uid}-body`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#ffffff" />
          <stop offset="1" stopColor="#cfdcee" />
        </linearGradient>
        <filter id={`${uid}-blur`} x="-20%" y="-50%" width="140%" height="200%">
          <feGaussianBlur stdDeviation="7" />
        </filter>
      </defs>

      <rect width="1600" height="700" fill={`url(#${uid}-sky)`} />
      {stars.map((s) => (
        <circle key={s.i} cx={s.x} cy={s.y} r={s.r} fill="#fff" opacity={s.o} />
      ))}
      <circle cx={look.sun.x} cy={look.sun.y} r={look.sun.r * 9} fill={`url(#${uid}-glow)`} />
      {look.moon ? (
        <path
          d={`M${look.sun.x - 4} ${look.sun.y - look.sun.r}a${look.sun.r} ${look.sun.r} 0 1 0 ${look.sun.r * 1.1} ${look.sun.r * 1.9}a${look.sun.r * 0.82} ${look.sun.r * 0.82} 0 1 1 ${-look.sun.r * 1.1} ${-look.sun.r * 1.9}z`}
          fill={look.sun.core}
        />
      ) : (
        <circle cx={look.sun.x} cy={look.sun.y} r={look.sun.r} fill={look.sun.core} />
      )}

      <g className={styles.driftFar}>{cloudLayer(FAR_CLOUDS, 0.55, false)}</g>

      <path d={ridgePath(BACK_RIDGE, 700)} fill={`url(#${uid}-far)`} />
      {snowCaps(BACK_RIDGE, look.snow, 340)}
      <g className={styles.driftMid}>{cloudLayer(MID_CLOUDS, 0.8)}</g>
      <path d={ridgePath(FRONT_RIDGE, 700)} fill={`url(#${uid}-near)`} />
      {snowCaps(FRONT_RIDGE, look.snow, 400)}
      <rect x="0" y="420" width="1600" height="200" fill={`url(#${uid}-mist)`} />

      {plane && (
        <g className={styles.plane}>
          <g transform="translate(0 0)">
            <path d="M860 258L420 440" stroke={`url(#${uid}-trail)`} strokeWidth="16" strokeLinecap="round" filter={`url(#${uid}-blur)`} opacity="0.7" />
            <path d="M850 252L440 424" stroke={`url(#${uid}-trail)`} strokeWidth="5" strokeLinecap="round" />
            <path d="M870 266L470 436" stroke={`url(#${uid}-trail)`} strokeWidth="3" strokeLinecap="round" opacity="0.8" />
            <g transform="translate(790 190) rotate(-14 130 45) scale(0.9)">
              <path d="M118 40L96 14L122 14L156 38z" fill="#b8cae2" />
              <path d="M10 46C10 36 60 30 150 31L215 33C238 35 250 42 252 46C250 51 238 56 215 58L150 60C60 62 10 56 10 46z" fill={`url(#${uid}-body)`} />
              <path d="M22 40L4 6L32 6L66 36z" fill="#ffc20e" />
              <path d="M14 22l12 0" stroke="#12263f" strokeWidth="2.4" strokeLinecap="round" />
              <path d="M26 50L2 58L24 60z" fill="#aebfd6" />
              <path d="M12 47C90 50 200 50 252 46" fill="none" stroke="#ffc20e" strokeWidth="3" />
              <path d="M110 54L66 90L98 90L162 56z" fill="#c4d3e8" />
              <ellipse cx="128" cy="68" rx="15" ry="7.5" fill="#eef3fa" />
              <ellipse cx="141" cy="68" rx="4" ry="6" fill="#4a5f7e" />
              {Array.from({ length: 16 }, (_, i) => (
                <rect key={i} x={74 + i * 7.4} y="39" width="3.6" height="4.6" rx="1.6" fill="#27466d" />
              ))}
              <path d="M222 38C232 38 240 41 244 45L224 45z" fill="#27466d" />
            </g>
          </g>
        </g>
      )}

      <g>
        {BACK_BUILDINGS.map((b, i) => (
          <rect key={i} x={b.x} y={610 - b.h} width={b.w} height={b.h} fill={look.skylineBack} opacity="0.7" />
        ))}
        {BACK_BUILDINGS.filter((_, i) => i % 3 === 0).map((b, i) => (
          <rect key={`a${i}`} x={b.x + b.w / 2 - 1} y={610 - b.h - 22} width="2" height="22" fill={look.skylineBack} opacity="0.7" />
        ))}
      </g>
      <g>
        {FRONT_BUILDINGS.map((b, i) => (
          <g key={i}>
            <rect x={b.x} y={610 - b.h} width={b.w} height={b.h} fill={look.skylineFront} />
            {Array.from({ length: Math.floor(b.h / 14) }, (_, r) =>
              Array.from({ length: Math.floor(b.w / 12) }, (_, c) =>
                (r * 7 + c * 3 + i) % 5 < 2 ? <rect key={`${r}-${c}`} x={b.x + 6 + c * 12} y={610 - b.h + 8 + r * 14} width="4" height="5" rx="1" fill={look.window} opacity="0.75" /> : null,
              ),
            )}
          </g>
        ))}
      </g>

      <g>
        <path d="M420 610V566C420 548 440 540 470 540H1130C1160 540 1180 548 1180 566V610z" fill={look.terminal} />
        <path d="M400 548C560 508 740 496 800 496S1040 508 1200 548V556C1040 520 860 510 800 510S560 520 400 556z" fill={look.skylineFront} />
        <path d="M400 548C560 508 740 496 800 496S1040 508 1200 548" fill="none" stroke="#ffd66b" strokeOpacity="0.5" strokeWidth="2" />
        <rect x="446" y="568" width="708" height="34" fill="#0b1a30" opacity="0.65" />
        {terminalWindows.map((w, i) =>
          w.lit ? <rect key={i} x={w.x} y="574" width="9" height="22" rx="1.5" fill={look.window} opacity="0.85" /> : null,
        )}
        <rect x="446" y="600" width="708" height="4" fill="#ffffff" opacity="0.12" />
        <path d="M1226 610L1236 452H1264L1274 610z" fill={look.skylineFront} />
        <path d="M1218 452L1228 420H1272L1282 452z" fill={look.terminal} />
        <rect x="1230" y="428" width="40" height="14" fill={look.window} opacity="0.9" />
        <rect x="1248" y="388" width="4" height="34" fill={look.skylineFront} />
        <circle cx="1250" cy="386" r="4" fill="#ff5a4a" />
        <g transform="translate(300 566) scale(0.42)">
          <path d="M10 46C10 36 60 30 150 31L215 33C238 35 250 42 252 46C250 51 238 56 215 58L150 60C60 62 10 56 10 46z" fill="#d8e3f2" />
          <path d="M22 40L4 -6L32 -6L66 36z" fill="#ffc20e" />
          <path d="M110 54L66 80L98 80L162 56z" fill="#b8cae2" />
        </g>
        <g transform="translate(1030 566) scale(0.42)">
          <path d="M10 46C10 36 60 30 150 31L215 33C238 35 250 42 252 46C250 51 238 56 215 58L150 60C60 62 10 56 10 46z" fill="#d8e3f2" />
          <path d="M22 40L4 -6L32 -6L66 36z" fill="#ffc20e" />
          <path d="M110 54L66 80L98 80L162 56z" fill="#b8cae2" />
        </g>
      </g>

      <rect x="0" y="610" width="1600" height="90" fill={`url(#${uid}-ground)`} />
      <path d="M0 640H1600" stroke="#ffffff" strokeOpacity="0.18" strokeWidth="2" strokeDasharray="38 26" />
      {Array.from({ length: 64 }, (_, i) => (
        <circle key={i} cx={12 + i * 25} cy="622" r="2.4" fill={i % 4 === 0 ? '#7fd0ff' : '#ffd66b'} opacity="0.85" />
      ))}

      <g className={styles.driftNear}>{cloudLayer(NEAR_CLOUDS, 0.4, false)}</g>
    </svg>
  );
}
