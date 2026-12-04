import type { ReactNode } from 'react';
import { seeded } from './useUid';

/** Small drawing parts shared by the city postcards and the hero scene. */

interface CloudProps {
  x: number;
  y: number;
  s?: number;
  o?: number;
  fill?: string;
  shade?: string;
}

export function Cloud({ x, y, s = 1, o = 0.9, fill = '#ffffff', shade }: CloudProps) {
  return (
    <g transform={`translate(${x} ${y}) scale(${s})`} opacity={o}>
      {shade && (
        <g fill={shade} transform="translate(0 2.4)">
          <rect x="-20" y="0" width="40" height="9" rx="4.5" />
          <circle cx="-8" cy="1" r="8" />
          <circle cx="4" cy="-3" r="10" />
          <circle cx="15" cy="3" r="6" />
        </g>
      )}
      <g fill={fill}>
        <rect x="-20" y="0" width="40" height="9" rx="4.5" />
        <circle cx="-8" cy="1" r="8" />
        <circle cx="4" cy="-3" r="10" />
        <circle cx="15" cy="3" r="6" />
      </g>
    </g>
  );
}

interface TreeProps {
  x: number;
  y: number;
  s?: number;
  leaf: string;
  trunk?: string;
  blossom?: string;
}

/** A round-canopy tree standing on y. */
export function Tree({ x, y, s = 1, leaf, trunk = '#3b2a22', blossom }: TreeProps) {
  const dots: ReactNode[] = [];
  if (blossom) {
    const rnd = seeded(Math.round(x * 7 + y));
    for (let i = 0; i < 9; i += 1) dots.push(<circle key={i} cx={-9 + rnd() * 18} cy={-24 + rnd() * 16} r="1.6" fill={blossom} />);
  }
  return (
    <g transform={`translate(${x} ${y}) scale(${s})`}>
      <rect x="-1.6" y="-14" width="3.2" height="14" rx="1" fill={trunk} />
      <circle cx="0" cy="-22" r="11" fill={leaf} />
      <circle cx="-8" cy="-16" r="8" fill={leaf} />
      <circle cx="8" cy="-16" r="8" fill={leaf} />
      <circle cx="-3" cy="-26" r="6" fill="#fff" opacity="0.1" />
      {dots}
    </g>
  );
}

interface PalmProps {
  x: number;
  y: number;
  s?: number;
  lean?: number;
  leaf: string;
  trunk?: string;
}

/** A coconut palm with a leaning trunk and a crown of fronds. */
export function Palm({ x, y, s = 1, lean = 8, leaf, trunk = '#6a4a32' }: PalmProps) {
  const top = { x: lean, y: -46 };
  const fronds = [-165, -128, -92, -52, -14, 24, 58];
  return (
    <g transform={`translate(${x} ${y}) scale(${s})`}>
      <path d={`M-2 0 Q${lean * 0.2} -24 ${top.x - 1.4} ${top.y} L${top.x + 1.6} ${top.y} Q${lean * 0.6 + 3} -24 2.4 0z`} fill={trunk} />
      <g transform={`translate(${top.x} ${top.y})`}>
        {fronds.map((a) => (
          <g key={a} transform={`rotate(${a})`}>
            <path d="M0 0C7-9 20-9 29 1C20-3 8-3 0 0z" fill={leaf} />
          </g>
        ))}
        <circle cx="-1.5" cy="2.5" r="2" fill={trunk} />
        <circle cx="2" cy="3" r="2" fill={trunk} />
      </g>
    </g>
  );
}

interface LitWindowsProps {
  x: number;
  y: number;
  w: number;
  h: number;
  seed: number;
  color: string;
  step?: number;
  chance?: number;
}

/** A scatter of lit windows over a rectangle. */
export function LitWindows({ x, y, w, h, seed, color, step = 5, chance = 0.45 }: LitWindowsProps) {
  const rnd = seeded(seed);
  const cells: ReactNode[] = [];
  for (let cy = y + 3; cy < y + h - 2; cy += step) {
    for (let cx = x + 2.5; cx < x + w - 2; cx += step) {
      if (rnd() < chance) cells.push(<rect key={`${cx}-${cy}`} x={cx} y={cy} width="2" height="2.4" rx="0.4" fill={color} />);
    }
  }
  return <g opacity="0.9">{cells}</g>;
}

/** Slender tower with balcony rings and a domed cupola, used for minarets. */
export function Minaret({ cx, top, base, w, body, trim, dark }: { cx: number; top: number; base: number; w: number; body: string; trim: string; dark: string }) {
  const rings = [top + (base - top) * 0.28, top + (base - top) * 0.5, top + (base - top) * 0.72];
  return (
    <g>
      <rect x={cx - w / 2} y={top} width={w} height={base - top} fill={body} />
      <rect x={cx} y={top} width={w / 2} height={base - top} fill={dark} opacity="0.3" />
      {rings.map((y) => (
        <g key={y}>
          <rect x={cx - w * 0.85} y={y} width={w * 1.7} height="2.2" rx="1" fill={trim} />
          <rect x={cx - w * 0.55} y={y - 3.6} width={w * 1.1} height="3.6" rx="0.6" fill={body} />
        </g>
      ))}
      <path d={`M${cx - w * 0.9} ${top} a${w * 0.9} ${w * 0.9} 0 0 1 ${w * 1.8} 0z`} fill={trim} />
      <rect x={cx - 0.5} y={top - w * 0.9 - 4} width="1" height="4" fill={dark} />
      <circle cx={cx} cy={top - w * 0.9 - 4.5} r="1.1" fill={trim} />
    </g>
  );
}

/** Truss lattice between a top chord and a bottom chord. */
export function trussPath(x0: number, x1: number, top: (x: number) => number, bottom: number, panels: number): string {
  const parts: string[] = [];
  const dx = (x1 - x0) / panels;
  for (let i = 0; i <= panels; i += 1) {
    const x = x0 + i * dx;
    parts.push(`M${x.toFixed(1)} ${top(x).toFixed(1)}V${bottom}`);
    if (i < panels) {
      const nx = x + dx;
      parts.push(`M${x.toFixed(1)} ${bottom}L${nx.toFixed(1)} ${top(nx).toFixed(1)}`);
    }
  }
  return parts.join('');
}

/** Many small ripples on water. */
export function Ripples({ x, y, w, h, seed, color, count = 14 }: { x: number; y: number; w: number; h: number; seed: number; color: string; count?: number }) {
  const rnd = seeded(seed);
  const lines: ReactNode[] = [];
  for (let i = 0; i < count; i += 1) {
    const rx = x + rnd() * w;
    const ry = y + rnd() * h;
    const rw = 8 + rnd() * 22;
    lines.push(<rect key={i} x={rx} y={ry} width={rw} height="1.2" rx="0.6" fill={color} opacity={0.18 + rnd() * 0.25} />);
  }
  return <g>{lines}</g>;
}
