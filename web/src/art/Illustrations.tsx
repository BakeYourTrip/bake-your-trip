import type { ReactNode } from 'react';
import { PLANE_PATH } from './Icon';
import { Cloud } from './scenePieces';
import { seeded } from './useUid';
import styles from './Illustrations.module.css';

interface ArtProps {
  className?: string;
  /** Accessible description; without it the picture is decorative. */
  label?: string;
}

function Frame({ className, label, children, viewBox = '0 0 240 180' }: ArtProps & { children: ReactNode; viewBox?: string }) {
  const a11y = label ? { role: 'img', 'aria-label': label } : { 'aria-hidden': true as const };
  return (
    <svg className={[styles.art, className].filter(Boolean).join(' ')} viewBox={viewBox} focusable="false" {...a11y}>
      {children}
    </svg>
  );
}

const NAVY = '#12263f';
const YELLOW = '#ffc20e';

function Plane({ x, y, s = 1, rot = 0, fill = NAVY }: { x: number; y: number; s?: number; rot?: number; fill?: string }) {
  return (
    <g transform={`translate(${x} ${y}) rotate(${rot}) scale(${s}) translate(-12 -12)`}>
      <path d={PLANE_PATH} fill={fill} stroke={fill} strokeWidth="1" strokeLinejoin="round" />
    </g>
  );
}

function Sparkle({ x, y, s = 1, fill = YELLOW }: { x: number; y: number; s?: number; fill?: string }) {
  return <path transform={`translate(${x} ${y}) scale(${s})`} d="M0 -6C0.8 -2 2 -0.8 6 0C2 0.8 0.8 2 0 6C-0.8 2 -2 0.8 -6 0C-2 -0.8 -0.8 -2 0 -6z" fill={fill} />;
}

/** A suitcase heading out on its own: shown when there are no trips yet. */
export function NoTripsArt(props: ArtProps) {
  return (
    <Frame {...props}>
      <circle cx="120" cy="92" r="70" fill="#fff3cf" />
      <ellipse cx="120" cy="156" rx="64" ry="8" fill={NAVY} opacity="0.1" />
      <Cloud x={44} y={58} s={0.9} o={1} fill="#fff" shade="#dbe7f3" />
      <Cloud x={200} y={112} s={0.7} o={1} fill="#fff" shade="#dbe7f3" />
      <path d="M104 78v-9a7 7 0 0 1 7-7h18a7 7 0 0 1 7 7v9" fill="none" stroke={NAVY} strokeWidth="5" strokeLinecap="round" />
      <rect x="76" y="76" width="88" height="70" rx="16" fill={YELLOW} />
      <rect x="76" y="76" width="88" height="70" rx="16" fill="none" stroke={NAVY} strokeWidth="3.5" />
      <rect x="97" y="76" width="9" height="70" fill="#e5a600" />
      <rect x="134" y="76" width="9" height="70" fill="#e5a600" />
      <rect x="112" y="104" width="16" height="11" rx="3" fill={NAVY} />
      <circle cx="120" cy="109.5" r="1.8" fill={YELLOW} />
      <circle cx="152" cy="128" r="8" fill="#1fa6a0" stroke="#fff" strokeWidth="2" />
      <Plane x={152} y={128} s={0.42} rot={-30} fill="#fff" />
      <rect x="86" y="146" width="10" height="7" rx="3" fill={NAVY} />
      <rect x="144" y="146" width="10" height="7" rx="3" fill={NAVY} />
      <path d="M170 70C196 54 176 34 204 28" fill="none" stroke={NAVY} strokeWidth="2.6" strokeLinecap="round" strokeDasharray="1 7" />
      <Plane x={210} y={26} s={1.1} rot={-20} />
      <Sparkle x={40} y={106} s={1.1} />
      <Sparkle x={188} y={74} s={0.8} fill="#ff7a59" />
      <Sparkle x={66} y={32} s={0.7} fill="#1fa6a0" />
    </Frame>
  );
}

/** A calendar page with no plane on it: shown when a search finds no flights. */
export function NoFlightsArt(props: ArtProps) {
  return (
    <Frame {...props}>
      <circle cx="120" cy="92" r="72" fill="#e3effa" />
      <ellipse cx="120" cy="160" rx="62" ry="7" fill={NAVY} opacity="0.1" />
      <Cloud x={42} y={52} s={0.9} o={1} fill="#fff" shade="#cfe0f0" />
      <Cloud x={204} y={128} s={0.75} o={1} fill="#fff" shade="#cfe0f0" />
      <rect x="66" y="40" width="108" height="108" rx="18" fill="#fff" stroke={NAVY} strokeWidth="3.5" />
      <path d="M66 62V58a18 18 0 0 1 18-18h72a18 18 0 0 1 18 18v4z" fill={YELLOW} />
      <path d="M66 62H174" stroke={NAVY} strokeWidth="3.5" />
      <rect x="92" y="30" width="7" height="20" rx="3.5" fill={NAVY} />
      <rect x="141" y="30" width="7" height="20" rx="3.5" fill={NAVY} />
      {[0, 1, 2, 3].map((r) =>
        [0, 1, 2, 3, 4].map((c) => <circle key={`${r}-${c}`} cx={84 + c * 18} cy={80 + r * 17} r="2.3" fill="#c9d5e4" />),
      )}
      <circle cx="120" cy="108" r="25" fill="#fff" stroke={NAVY} strokeWidth="3" />
      <Plane x={120} y={108} s={1.45} rot={-20} />
      <path d="M100 128L140 88" stroke="#ff7a59" strokeWidth="4.5" strokeLinecap="round" />
      <path d="M190 54a13 13 0 1 0 8 22a10 10 0 1 1-8-22z" fill={YELLOW} />
      <Sparkle x={56} y={118} s={0.9} fill="#1fa6a0" />
      <Sparkle x={196} y={98} s={0.7} />
    </Frame>
  );
}

/** A storm cloud over a plane: shown when something went wrong loading. */
export function ErrorArt(props: ArtProps) {
  return (
    <Frame {...props}>
      <circle cx="120" cy="92" r="72" fill="#fdeceb" />
      <ellipse cx="120" cy="160" rx="62" ry="7" fill={NAVY} opacity="0.1" />
      <g>
        <ellipse cx="118" cy="68" rx="50" ry="24" fill="#3a4d68" />
        <circle cx="86" cy="62" r="22" fill="#3a4d68" />
        <circle cx="122" cy="48" r="28" fill="#4a5f7e" />
        <circle cx="152" cy="62" r="20" fill="#3a4d68" />
        <ellipse cx="118" cy="74" rx="52" ry="14" fill="#2c3d57" opacity="0.5" />
      </g>
      <path d="M124 72L108 100h13l-6 22 22-30h-13l8-20z" fill={YELLOW} stroke={NAVY} strokeWidth="2.4" strokeLinejoin="round" />
      {[[80, 92], [92, 108], [150, 96], [162, 112], [70, 112]].map(([x, y]) => (
        <path key={`${x}-${y}`} d={`M${x} ${y}l-3 8`} stroke="#6fb6e8" strokeWidth="3" strokeLinecap="round" />
      ))}
      <path d="M44 138C80 128 112 148 150 134" fill="none" stroke={NAVY} strokeWidth="2.4" strokeLinecap="round" strokeDasharray="1 7" />
      <Plane x={170} y={130} s={1.5} rot={-12} />
      <Sparkle x={196} y={64} s={0.7} fill="#ff7a59" />
      <Sparkle x={48} y={86} s={0.7} fill="#6fb6e8" />
    </Frame>
  );
}

/** Lost luggage on a belt: the 404 picture. */
export function NotFoundArt(props: ArtProps) {
  return (
    <Frame {...props}>
      <circle cx="120" cy="88" r="72" fill="#fff3cf" />
      <Cloud x={42} y={46} s={0.9} o={1} fill="#fff" shade="#f1e2b4" />
      <Cloud x={206} y={64} s={0.7} o={1} fill="#fff" shade="#f1e2b4" />
      <rect x="18" y="130" width="204" height="16" rx="8" fill="#284a73" />
      <rect x="22" y="132" width="196" height="4" rx="2" fill="#3d6190" />
      {Array.from({ length: 12 }, (_, i) => (
        <rect key={i} x={30 + i * 16} y="139" width="8" height="3" rx="1.5" fill="#12263f" opacity="0.6" />
      ))}
      <rect x="34" y="146" width="6" height="16" fill="#12263f" />
      <rect x="200" y="146" width="6" height="16" fill="#12263f" />
      <g transform="rotate(-7 118 100)">
        <path d="M104 70v-8a6 6 0 0 1 6-6h20a6 6 0 0 1 6 6v8" fill="none" stroke={NAVY} strokeWidth="5" strokeLinecap="round" />
        <rect x="76" y="68" width="84" height="62" rx="14" fill="#ff7a59" />
        <rect x="76" y="68" width="84" height="62" rx="14" fill="none" stroke={NAVY} strokeWidth="3.5" />
        <rect x="95" y="68" width="8" height="62" fill="#e0603f" />
        <rect x="133" y="68" width="8" height="62" fill="#e0603f" />
        <rect x="109" y="94" width="18" height="12" rx="3" fill={NAVY} />
      </g>
      <path d="M150 82C168 82 172 96 166 108" fill="none" stroke={NAVY} strokeWidth="2" />
      <g transform="rotate(10 168 124)">
        <rect x="156" y="108" width="26" height="34" rx="5" fill="#fff" stroke={NAVY} strokeWidth="2.6" />
        <circle cx="169" cy="114" r="2.4" fill="none" stroke={NAVY} strokeWidth="1.6" />
        <path d="M163.4 126a5.6 5.6 0 1 1 7.6 5.2c-1.4.6-2 1.4-2 2.8M169 138.2v.1" fill="none" stroke={NAVY} strokeWidth="2.4" strokeLinecap="round" />
      </g>
      <path d="M44 100C56 76 84 86 96 56" fill="none" stroke={NAVY} strokeWidth="2.6" strokeLinecap="round" strokeDasharray="1 7" />
      <Plane x={100} y={50} s={1.2} rot={-30} />
      <Sparkle x={196} y={42} s={0.9} fill="#1fa6a0" />
      <Sparkle x={36} y={80} s={0.8} fill="#ff7a59" />
    </Frame>
  );
}

/** A route with a pin: a quiet general empty state. */
export function EmptyArt(props: ArtProps) {
  return (
    <Frame {...props}>
      <circle cx="120" cy="92" r="70" fill="#e3effa" />
      <ellipse cx="120" cy="156" rx="62" ry="7" fill={NAVY} opacity="0.1" />
      <Cloud x={46} y={52} s={0.9} o={1} fill="#fff" shade="#cfe0f0" />
      <Cloud x={198} y={126} s={0.8} o={1} fill="#fff" shade="#cfe0f0" />
      <path d="M52 138C84 150 96 108 130 112S176 88 184 62" fill="none" stroke={NAVY} strokeWidth="2.8" strokeLinecap="round" strokeDasharray="1 8" />
      <circle cx="52" cy="138" r="7" fill="#fff" stroke={NAVY} strokeWidth="3" />
      <path d="M184 40c-11 0-19 8-19 18 0 13 19 30 19 30s19-17 19-30c0-10-8-18-19-18z" fill="#ff7a59" stroke={NAVY} strokeWidth="3" strokeLinejoin="round" />
      <circle cx="184" cy="58" r="7" fill="#fff" stroke={NAVY} strokeWidth="2.6" />
      <Plane x={116} y={104} s={1.5} rot={-24} fill={YELLOW} />
      <Sparkle x={70} y={72} s={0.9} />
      <Sparkle x={206} y={100} s={0.7} fill="#1fa6a0" />
    </Frame>
  );
}

type FeatureKind = 'fare' | 'refund' | 'chat' | 'business';

/** Small vignettes for the feature cards on the home page. */
export function FeatureArt({ kind, className }: { kind: FeatureKind; className?: string }) {
  const body: Record<FeatureKind, ReactNode> = {
    fare: (
      <>
        <rect x="26" y="22" width="86" height="58" rx="12" fill="#fff" opacity="0.65" transform="rotate(-6 70 51)" />
        <rect x="42" y="18" width="92" height="62" rx="12" fill="#fff" stroke={NAVY} strokeWidth="2.4" />
        <rect x="52" y="30" width="36" height="6" rx="3" fill={NAVY} />
        <rect x="52" y="42" width="56" height="5" rx="2.5" fill="#c9d5e4" />
        <rect x="52" y="54" width="46" height="5" rx="2.5" fill="#c9d5e4" />
        <rect x="104" y="60" width="24" height="14" rx="7" fill="#1b8a5a" />
        <path d="M110 67l3 3 6-6" fill="none" stroke="#fff" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
      </>
    ),
    refund: (
      <>
        <circle cx="50" cy="50" r="26" fill={YELLOW} stroke={NAVY} strokeWidth="2.6" />
        <path d="M40 40h20M40 48h20M42 40c10 0 10 14 0 14l12 10" fill="none" stroke={NAVY} strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
        <path d="M84 36a22 22 0 0 1 26 22" fill="none" stroke={NAVY} strokeWidth="2.6" strokeLinecap="round" strokeDasharray="1 6" />
        <path d="M108 52l4 8 7-6" fill="none" stroke={NAVY} strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" />
        <circle cx="92" cy="80" r="5" fill="#d9822b" />
        <path d="M97 80H118" stroke="#c9d5e4" strokeWidth="3" strokeLinecap="round" />
        <circle cx="123" cy="80" r="5" fill="none" stroke="#1b8a5a" strokeWidth="2.6" />
      </>
    ),
    chat: (
      <>
        <rect x="22" y="20" width="76" height="34" rx="14" fill="#fff" stroke={NAVY} strokeWidth="2.4" />
        <path d="M38 54l-4 12 14-12z" fill="#fff" stroke={NAVY} strokeWidth="2.4" strokeLinejoin="round" />
        <path d="M38 53h12" stroke="#fff" strokeWidth="3" />
        <rect x="34" y="31" width="40" height="5" rx="2.5" fill="#c9d5e4" />
        <rect x="34" y="40" width="26" height="5" rx="2.5" fill="#c9d5e4" />
        <rect x="68" y="46" width="70" height="34" rx="14" fill={YELLOW} stroke={NAVY} strokeWidth="2.4" />
        <circle cx="90" cy="63" r="3" fill={NAVY} />
        <circle cx="103" cy="63" r="3" fill={NAVY} />
        <circle cx="116" cy="63" r="3" fill={NAVY} />
      </>
    ),
    business: (
      <>
        <rect x="26" y="30" width="38" height="52" rx="6" fill={NAVY} />
        <rect x="56" y="48" width="30" height="34" rx="6" fill="#284a73" />
        {[0, 1, 2, 3].map((r) => [0, 1].map((c) => <rect key={`${r}-${c}`} x={33 + c * 14} y={38 + r * 11} width="7" height="6" rx="1.5" fill={YELLOW} opacity={(r + c) % 3 === 0 ? 0.35 : 0.95} />))}
        {[0, 1, 2].map((r) => <rect key={r} x={63 + (r % 2) * 11} y={55 + r * 8} width="6" height="5" rx="1.5" fill="#fff" opacity="0.7" />)}
        <rect x="94" y="52" width="44" height="30" rx="8" fill={YELLOW} stroke={NAVY} strokeWidth="2.4" />
        <path d="M107 52v-5a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4v5" fill="none" stroke={NAVY} strokeWidth="2.4" />
        <path d="M94 64h44" stroke={NAVY} strokeWidth="2.2" />
        <rect x="111" y="61" width="10" height="7" rx="2" fill={NAVY} />
        <Plane x={118} y={22} s={0.9} rot={-24} />
        <path d="M60 24C78 28 92 20 106 22" fill="none" stroke={NAVY} strokeWidth="2" strokeLinecap="round" strokeDasharray="1 6" />
      </>
    ),
  };
  return (
    <svg className={[styles.feature, className].filter(Boolean).join(' ')} viewBox="0 0 160 100" aria-hidden="true" focusable="false">
      {body[kind]}
    </svg>
  );
}

/** Confetti around a tick for the confirmation page. */
export function SuccessBurst({ className, size = 132 }: { className?: string; size?: number }) {
  const rnd = seeded(8);
  const colors = [YELLOW, '#ff7a59', '#1fa6a0', '#2f6fb5', '#ff5fa8'];
  const bits = Array.from({ length: 22 }, (_, i) => {
    const a = (i / 22) * Math.PI * 2 + rnd() * 0.3;
    const r = 52 + rnd() * 12;
    return { x: 66 + Math.cos(a) * r, y: 66 + Math.sin(a) * r, c: colors[i % colors.length], t: i % 3, rot: rnd() * 180, i };
  });
  return (
    <svg className={[styles.burst, className].filter(Boolean).join(' ')} width={size} height={size} viewBox="0 0 132 132" aria-hidden="true" focusable="false">
      {bits.map((b) => (
        <g key={b.i} transform={`translate(${b.x.toFixed(1)} ${b.y.toFixed(1)}) rotate(${b.rot.toFixed(0)})`}>
          <g className={styles.bit} style={{ animationDelay: `${(b.i % 7) * 40}ms` }}>
            {b.t === 0 && <rect x="-3" y="-1.6" width="6" height="3.2" rx="1" fill={b.c} />}
            {b.t === 1 && <circle r="2.4" fill={b.c} />}
            {b.t === 2 && <path d="M0 -3.4L3.2 2.6H-3.2z" fill={b.c} />}
          </g>
        </g>
      ))}
      <circle cx="66" cy="66" r="34" fill="#1b8a5a" />
      <circle cx="66" cy="66" r="34" fill="none" stroke="#fff" strokeOpacity="0.35" strokeWidth="3" />
      <path className={styles.tick} d="M50 67l11 11 21-23" fill="none" stroke="#fff" strokeWidth="7" strokeLinecap="round" strokeLinejoin="round" pathLength="1" />
    </svg>
  );
}
