import type { CSSProperties } from 'react';
import { cityMeta } from './cities';
import { SCENES } from './cityScenes';
import { Cloud } from './scenePieces';
import { seeded, useUid } from './useUid';

interface CityArtProps {
  /** Airport code, for example DEL. */
  code: string;
  className?: string;
  style?: CSSProperties;
  /** Accessible description. Without it the postcard is decorative. */
  label?: string;
  /** How the 3:2 picture fits its box. Wide banners crop with slice. */
  fit?: 'slice' | 'meet';
}

const CLOUD_TINT: Record<string, { fill: string; shade?: string }> = {
  dawn: { fill: '#fff4ee', shade: '#f2c4bd' },
  morning: { fill: '#ffffff', shade: '#cfe6f3' },
  day: { fill: '#ffffff', shade: '#d3e4f2' },
  sunset: { fill: '#ffd9c8', shade: '#e9908a' },
  dusk: { fill: '#c7b3e6', shade: '#8a6fb5' },
  night: { fill: '#8fa6c8', shade: '#52688d' },
};

/** A 3:2 illustrated postcard of a city: its own palette, time of day and landmark. */
export default function CityArt({ code, className, style, label, fit = 'slice' }: CityArtProps) {
  const uid = useUid('ca');
  const meta = cityMeta(code);
  const scene = SCENES[code] ?? SCENES.DEL;
  const p = meta.palette;
  const tint = CLOUD_TINT[meta.timeOfDay];
  const a11y = label ? { role: 'img', 'aria-label': label } : { 'aria-hidden': true as const };

  const rnd = seeded(code.charCodeAt(0) * 31 + code.charCodeAt(2));
  const stars = scene.stars
    ? Array.from({ length: 34 }, (_, i) => ({ x: rnd() * 300, y: rnd() * 90, r: 0.4 + rnd() * 0.9, o: 0.4 + rnd() * 0.6, i }))
    : [];

  return (
    <svg
      className={className}
      style={style}
      viewBox="0 0 300 200"
      preserveAspectRatio={fit === 'slice' ? 'xMidYMid slice' : 'xMidYMid meet'}
      focusable="false"
      {...a11y}
    >
      <defs>
        <linearGradient id={`${uid}-sky`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={p.skyTop} />
          <stop offset="0.55" stopColor={p.skyMid} />
          <stop offset="1" stopColor={p.skyLow} />
        </linearGradient>
        <radialGradient id={`${uid}-glow`}>
          <stop offset="0" stopColor={p.glow} stopOpacity="0.9" />
          <stop offset="0.45" stopColor={p.glow} stopOpacity="0.28" />
          <stop offset="1" stopColor={p.glow} stopOpacity="0" />
        </radialGradient>
        <radialGradient id={`${uid}-vig`} cx="0.5" cy="0.45" r="0.8">
          <stop offset="0.6" stopColor="#0a1627" stopOpacity="0" />
          <stop offset="1" stopColor="#0a1627" stopOpacity="0.28" />
        </radialGradient>
        <pattern id={`${uid}-grain`} width="3" height="3" patternUnits="userSpaceOnUse">
          <circle cx="0.8" cy="0.8" r="0.42" fill="#fff" />
          <circle cx="2.3" cy="2.1" r="0.32" fill="#0a1627" />
        </pattern>
      </defs>
      <rect width="300" height="200" fill={`url(#${uid}-sky)`} />
      {stars.map((s) => (
        <circle key={s.i} cx={s.x} cy={s.y} r={s.r} fill="#fff" opacity={s.o} />
      ))}
      {scene.sun.r > 0 && (
        <>
          <circle cx={scene.sun.x} cy={scene.sun.y} r={scene.sun.r * 4.6} fill={`url(#${uid}-glow)`} />
          <circle cx={scene.sun.x} cy={scene.sun.y} r={scene.sun.r} fill={p.sun} />
        </>
      )}
      {scene.moon && (
        <>
          <circle cx={scene.moon.x} cy={scene.moon.y} r={scene.moon.r * 3.4} fill={`url(#${uid}-glow)`} opacity="0.6" />
          <path
            d={`M${scene.moon.x - 2} ${scene.moon.y - scene.moon.r}a${scene.moon.r} ${scene.moon.r} 0 1 0 ${scene.moon.r * 1.1} ${scene.moon.r * 1.9}a${scene.moon.r * 0.82} ${scene.moon.r * 0.82} 0 1 1 ${-scene.moon.r * 1.1} ${-scene.moon.r * 1.9}z`}
            fill={p.sun}
          />
        </>
      )}
      {scene.clouds.map(([x, y, s, o]) => (
        <Cloud key={`${x}-${y}`} x={x} y={y} s={s} o={o} fill={tint.fill} shade={tint.shade} />
      ))}
      {scene.draw(p, uid)}
      <rect width="300" height="200" fill={`url(#${uid}-vig)`} />
      <rect width="300" height="200" fill={`url(#${uid}-grain)`} opacity="0.12" />
    </svg>
  );
}
