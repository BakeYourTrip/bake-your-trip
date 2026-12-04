import type { ReactNode } from 'react';
import { hashString, seeded } from './useUid';

interface BarcodeProps {
  /** Text the bars are drawn from, so the same ticket always gets the same code. */
  value: string;
  width?: number;
  height?: number;
  color?: string;
  className?: string;
}

/** A decorative barcode. It is a picture of a ticket code, not a scannable code. */
export function Barcode({ value, width = 220, height = 48, color = 'currentColor', className }: BarcodeProps) {
  const rnd = seeded(hashString(value));
  const bars: ReactNode[] = [];
  let x = 0;
  let i = 0;
  while (x < 200) {
    const w = 1 + Math.floor(rnd() * 3) * 1.1;
    bars.push(<rect key={i} x={x} y="0" width={w} height="40" fill={color} />);
    x += w + 1 + Math.floor(rnd() * 2) * 1.1;
    i += 1;
  }
  return (
    <svg className={className} width={width} height={height} viewBox="0 0 200 40" preserveAspectRatio="none" aria-hidden="true" focusable="false">
      {bars}
    </svg>
  );
}

interface QrMarkProps {
  value: string;
  size?: number;
  color?: string;
  className?: string;
}

const GRID = 21;

/** A decorative square code with the three corner finders. */
export function QrMark({ value, size = 84, color = 'currentColor', className }: QrMarkProps) {
  const rnd = seeded(hashString(`qr${value}`));
  const cells: ReactNode[] = [];
  const inFinder = (cx: number, cy: number) => (cx < 8 && cy < 8) || (cx > GRID - 9 && cy < 8) || (cx < 8 && cy > GRID - 9);
  for (let cy = 0; cy < GRID; cy += 1) {
    for (let cx = 0; cx < GRID; cx += 1) {
      if (!inFinder(cx, cy) && rnd() > 0.52) cells.push(<rect key={`${cx}-${cy}`} x={cx} y={cy} width="1.02" height="1.02" fill={color} />);
    }
  }
  const finder = (fx: number, fy: number) => (
    <g key={`${fx}-${fy}`}>
      <rect x={fx} y={fy} width="7" height="7" rx="1.4" fill={color} />
      <rect x={fx + 1} y={fy + 1} width="5" height="5" rx="0.8" fill="#fff" />
      <rect x={fx + 2} y={fy + 2} width="3" height="3" rx="0.5" fill={color} />
    </g>
  );
  return (
    <svg className={className} width={size} height={size} viewBox={`0 0 ${GRID} ${GRID}`} aria-hidden="true" focusable="false">
      {cells}
      {finder(0, 0)}
      {finder(GRID - 7, 0)}
      {finder(0, GRID - 7)}
    </svg>
  );
}
