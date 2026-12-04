import type { ReactNode } from 'react';
import type { CityPalette } from './cities';
import { LitWindows, Minaret, Palm, Ripples, Tree, trussPath } from './scenePieces';
import { seeded } from './useUid';

/** Everything between the sky and the foreground grain for each postcard (300 x 200 units). */
export interface Scene {
  sun: { x: number; y: number; r: number };
  moon?: { x: number; y: number; r: number };
  stars?: boolean;
  clouds: Array<[number, number, number, number]>;
  draw: (p: CityPalette, uid: string) => ReactNode;
}

const DEL: Scene = {
  sun: { x: 150, y: 120, r: 17 },
  clouds: [[44, 40, 1.1, 0.5], [236, 58, 1.3, 0.45], [120, 26, 0.8, 0.35]],
  draw: (p, uid) => (
    <>
      <path d="M0 144Q24 128 50 138T104 136T170 138T240 132T300 134V170H0z" fill={p.far} opacity="0.7" />
      <path d="M0 150Q40 138 80 146T170 144T260 142T300 146V170H0z" fill={p.mid} opacity="0.9" />
      <defs>
        <linearGradient id={`${uid}-road`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#b86a52" />
          <stop offset="1" stopColor="#8d4a3d" />
        </linearGradient>
      </defs>
      <path d="M0 156H300V200H0z" fill={p.ground} />
      <path d="M0 156H126L58 200H0z" fill={p.groundDark} opacity="0.55" />
      <path d="M300 156H174L242 200H300z" fill={p.groundDark} opacity="0.55" />
      <path d="M124 156H176L240 200H60z" fill={`url(#${uid}-road)`} />
      <path d="M131 160H169L194 178H106z" fill={p.skyLow} opacity="0.5" />
      <path d="M137 165H163L176 178H124z" fill={p.sun} opacity="0.35" />
      <rect x="98" y="154" width="104" height="4" fill={p.stoneDark} />
      <rect x="104" y="150" width="92" height="4" fill={p.stone} />
      <path d="M118 82H182V150H162V108a12 12 0 0 0-24 0V150H118Z" fill={p.stone} />
      <rect x="162" y="82" width="20" height="68" fill={p.stoneDark} opacity="0.45" />
      <rect x="118" y="108" width="6" height="42" fill={p.stoneLight} opacity="0.5" />
      <rect x="112" y="74" width="76" height="8" rx="1" fill={p.stoneLight} />
      <rect x="120" y="66" width="60" height="8" rx="1" fill={p.stone} />
      <rect x="128" y="60" width="44" height="6" rx="1" fill={p.stoneLight} />
      <path d="M136 60q14-17 28 0z" fill={p.stoneDark} />
      <circle cx="150" cy="47" r="2" fill={p.accent} />
      <rect x="150" y="43" width="1" height="6" fill={p.stoneDark} />
      {[90, 94.5, 99].map((y) => (
        <rect key={y} x="128" y={y} width="44" height="1.4" fill={p.stoneDark} opacity="0.4" />
      ))}
      <Tree x={34} y={152} s={1.25} leaf={p.leaf} />
      <Tree x={266} y={150} s={1.35} leaf={p.leaf} />
      <Tree x={82} y={156} s={0.8} leaf={p.leaf} />
      <Tree x={222} y={156} s={0.85} leaf={p.leaf} />
      <path d="M0 176Q60 168 120 182T300 176V200H0z" fill={p.groundDark} opacity="0.35" />
    </>
  ),
};

const BOM: Scene = {
  sun: { x: 214, y: 124, r: 14 },
  clouds: [[54, 36, 1.2, 0.45], [188, 52, 1.0, 0.4], [262, 28, 0.8, 0.35]],
  draw: (p, uid) => (
    <>
      <defs>
        <linearGradient id={`${uid}-sea`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#d8788a" />
          <stop offset="0.25" stopColor={p.ground} />
          <stop offset="1" stopColor={p.groundDark} />
        </linearGradient>
      </defs>
      <path d="M228 132V108h8V98l5-8 5 8v10h6V96l4-6 4 6v12h10v24z" fill={p.far} opacity="0.9" />
      <path d="M0 132V120h12v-8h8v10h10v-6h8v12h12v-8h10v16z" fill={p.far} opacity="0.55" />
      <rect x="0" y="132" width="300" height="68" fill={`url(#${uid}-sea)`} />
      {[[196, 136, 36], [200, 140, 28], [204, 144, 22], [208, 149, 14], [206, 154, 18], [210, 160, 9]].map(([x, y, w]) => (
        <rect key={`${x}-${y}`} x={x} y={y} width={w} height="1.8" rx="0.9" fill={p.sun} opacity="0.7" />
      ))}
      <Ripples x={0} y={136} w={280} h={30} seed={4} color="#ffffff" />
      <path d="M0 168H300V200H0z" fill="#3a3550" />
      <path d="M0 168H300V172H0z" fill="#58507a" />
      <rect x="66" y="164" width="88" height="6" fill={p.stoneDark} />
      <path d="M74 106H146V164H124V132a14 14 0 0 0-28 0V164H74Z" fill={p.stone} />
      <rect x="126" y="106" width="20" height="58" fill={p.stoneDark} opacity="0.4" />
      <rect x="70" y="98" width="80" height="8" rx="1" fill={p.stoneLight} />
      <path d="M96 98a14 13 0 0 1 28 0z" fill={p.stone} />
      <path d="M96 98a14 13 0 0 1 14-13v13z" fill={p.stoneLight} opacity="0.35" />
      <rect x="108.5" y="76" width="3" height="9" fill={p.stoneDark} />
      <circle cx="110" cy="74" r="2" fill={p.accent} />
      {[70, 140].map((x) => (
        <g key={x}>
          <rect x={x} y="84" width="10" height="14" fill={p.stone} />
          <path d={`M${x} 84a5 5 0 0 1 10 0z`} fill={p.stoneLight} />
          <rect x={x + 4.5} y="76" width="1" height="4" fill={p.stoneDark} />
        </g>
      ))}
      {[80, 134].map((x) => (
        <rect key={x} x={x} y="114" width="3.4" height="16" rx="1.7" fill={p.stoneDark} opacity="0.7" />
      ))}
      <rect x="74" y="140" width="22" height="3" fill={p.stoneLight} opacity="0.5" />
      <rect x="124" y="140" width="22" height="3" fill={p.stoneLight} opacity="0.5" />
      <g transform="translate(34 150)">
        <path d="M0 0L14-26V0z" fill="#fff" opacity="0.92" />
        <path d="M-2 0H16L12 6H2z" fill={p.accent} />
        <rect x="-0.5" y="-30" width="1" height="30" fill={p.stoneDark} />
      </g>
      <g transform="translate(258 146) scale(0.7)">
        <path d="M0 0L14-26V0z" fill="#fff" opacity="0.9" />
        <path d="M-2 0H16L12 6H2z" fill="#7a4aa0" />
      </g>
      {[40, 52, 220, 232, 244].map((x, i) => (
        <g key={x} fill="#1b1830" opacity="0.9">
          <circle cx={x} cy={182 + (i % 2)} r="2" />
          <rect x={x - 1.8} y={184 + (i % 2)} width="3.6" height="8" rx="1.4" />
        </g>
      ))}
    </>
  ),
};

const BLR: Scene = {
  sun: { x: 244, y: 40, r: 13 },
  clouds: [[60, 38, 1.4, 0.9], [190, 26, 1.1, 0.85], [262, 72, 0.9, 0.7], [110, 70, 0.8, 0.65]],
  draw: (p) => (
    <>
      <path d="M0 134Q30 118 60 128T120 126T190 130T250 122T300 128V160H0z" fill={p.far} opacity="0.75" />
      <path d="M0 142Q50 130 100 138T200 136T300 138V160H0z" fill={p.mid} opacity="0.85" />
      <rect x="0" y="152" width="300" height="48" fill={p.ground} />
      <path d="M0 152H300V158H0z" fill={p.groundDark} opacity="0.5" />
      <rect x="58" y="104" width="22" height="46" fill={p.stone} />
      <path d="M56 104L69 93L82 104z" fill={p.stoneDark} />
      <rect x="220" y="104" width="22" height="46" fill={p.stone} />
      <path d="M218 104L231 93L244 104z" fill={p.stoneDark} />
      <rect x="64" y="112" width="172" height="38" fill={p.stone} />
      <rect x="64" y="144" width="172" height="6" fill={p.stoneDark} opacity="0.45" />
      {Array.from({ length: 14 }, (_, i) => (
        <g key={i}>
          <rect x={70 + i * 11.4} y="121" width="5" height="9" rx="2.5" fill={p.stoneDark} opacity="0.75" />
          <rect x={70 + i * 11.4} y="134" width="5" height="8" rx="2.5" fill={p.stoneDark} opacity="0.55" />
        </g>
      ))}
      <rect x="118" y="98" width="64" height="52" fill={p.stoneLight} />
      <path d="M112 99L150 80L188 99z" fill={p.stoneLight} />
      <path d="M150 80L188 99H112z" fill="none" stroke={p.stoneDark} strokeWidth="1" opacity="0.5" />
      <circle cx="150" cy="92" r="3.6" fill={p.accent} />
      {Array.from({ length: 8 }, (_, i) => (
        <rect key={i} x={122 + i * 8.1} y="106" width="3.6" height="44" fill={p.stone} stroke={p.stoneDark} strokeWidth="0.4" />
      ))}
      <rect x="130" y="138" width="40" height="12" fill={p.stoneDark} opacity="0.55" />
      <rect x="132" y="72" width="36" height="8" fill={p.stone} />
      <path d="M134 72a16 15 0 0 1 32 0z" fill={p.stoneLight} />
      <rect x="140" y="56" width="20" height="6" fill={p.stone} />
      <path d="M141 56a9 9 0 0 1 18 0z" fill={p.stoneDark} />
      <rect x="149.5" y="36" width="1" height="12" fill={p.stoneDark} />
      <path d="M150.5 36l8 2.4-8 2.4z" fill={p.accent} />
      <rect x="102" y="150" width="96" height="3" fill={p.stoneLight} />
      <rect x="96" y="153" width="108" height="3" fill={p.stone} />
      <path d="M138 156H162L196 200H104z" fill={p.stoneLight} opacity="0.85" />
      <path d="M150 156L152 200" stroke={p.stoneDark} strokeWidth="0.6" opacity="0.3" />
      <Tree x={30} y={152} s={1.5} leaf={p.leaf} blossom={p.accent} />
      <Tree x={272} y={154} s={1.6} leaf={p.leaf} blossom="#ffb703" />
      <Tree x={86} y={160} s={0.9} leaf={p.leaf} />
      <Tree x={216} y={160} s={0.95} leaf={p.leaf} />
      <path d="M0 184Q70 176 150 188T300 182V200H0z" fill={p.groundDark} opacity="0.35" />
    </>
  ),
};

const HYD: Scene = {
  sun: { x: 150, y: 134, r: 10 },
  moon: { x: 238, y: 38, r: 13 },
  stars: true,
  clouds: [[54, 46, 1.2, 0.18], [214, 74, 1.0, 0.16]],
  draw: (p, uid) => {
    const lit = '#ffd77a';
    return (
      <>
        <defs>
          <radialGradient id={`${uid}-glow`} cx="0.5" cy="0.9" r="0.7">
            <stop offset="0" stopColor="#ffcf6a" />
            <stop offset="1" stopColor="#7a3a52" />
          </radialGradient>
        </defs>
        <path d="M0 150V126h10v-8l5-9 5 9v8h14v-12l6-6 6 6v12h18v-10h10v10h20v-4h12v4H300V150z" fill={p.far} opacity="0.75" />
        <path d="M200 150V120l5-6 5 6v-10l4-8 4 8v10l5-6 5 6v10l6-6 6 6V150z" fill={p.mid} opacity="0.8" />
        <Minaret cx={98} top={62} base={152} w={5} body={p.stoneDark} trim={p.stone} dark="#6a4a60" />
        <Minaret cx={202} top={62} base={152} w={5} body={p.stoneDark} trim={p.stone} dark="#6a4a60" />
        <Minaret cx={108} top={46} base={152} w={7} body={p.stone} trim={p.stoneLight} dark={p.stoneDark} />
        <Minaret cx={192} top={46} base={152} w={7} body={p.stone} trim={p.stoneLight} dark={p.stoneDark} />
        <rect x="112" y="104" width="76" height="48" fill={p.stone} />
        <rect x="150" y="104" width="38" height="48" fill={p.stoneDark} opacity="0.3" />
        <rect x="112" y="88" width="76" height="16" fill={p.stoneLight} />
        {Array.from({ length: 7 }, (_, i) => (
          <path key={i} d={`M${117 + i * 10} 104V96a2.6 2.6 0 0 1 5.2 0V104z`} fill="#4a2f55" />
        ))}
        {[117, 127, 137, 157, 167].map((x) => (
          <rect key={x} x={x + 1.4} y="98" width="2.4" height="3" fill={lit} opacity="0.9" />
        ))}
        <rect x="110" y="84" width="80" height="4" rx="1" fill={p.stone} />
        {[122, 178].map((x) => (
          <g key={x}>
            <rect x={x - 5} y="74" width="10" height="10" fill={p.stone} />
            <path d={`M${x - 6} 74a6 6 0 0 1 12 0z`} fill={p.stoneDark} />
            <rect x={x - 0.5} y="64" width="1" height="4" fill={p.stoneDark} />
          </g>
        ))}
        <path d="M138 84a12 11 0 0 1 24 0z" fill={p.stoneDark} />
        <rect x="149.5" y="66" width="1" height="7" fill={p.stoneDark} />
        <path d="M138 152V124a12 12 0 0 1 24 0V152z" fill={`url(#${uid}-glow)`} />
        <path d="M140 152V125a10 10 0 0 1 20 0V152z" fill="none" stroke={p.stoneLight} strokeWidth="1" opacity="0.7" />
        {[119, 170].map((x) => (
          <g key={x}>
            <path d={`M${x} 152V134a5.5 5.5 0 0 1 11 0V152z`} fill="#3a2540" />
            <path d={`M${x + 1.6} 152V135a3.9 3.9 0 0 1 7.8 0V152z`} fill={lit} opacity="0.55" />
          </g>
        ))}
        <path d="M0 152H300V200H0z" fill={p.ground} />
        <path d="M0 152H300V157H0z" fill={p.groundDark} opacity="0.7" />
        <path d="M118 156H182L226 200H74z" fill="#5a4262" opacity="0.7" />
        {[
          [14, '#d8523f'],
          [44, '#1fa6a0'],
          [236, '#ffb703'],
          [266, '#d8523f'],
        ].map(([x, c]) => (
          <g key={String(x)}>
            <path d={`M${Number(x) - 8} 172l3-12h10l3 12z`} fill={String(c)} />
            <rect x={Number(x) - 8} y="172" width="22" height="2" fill="#1c1428" opacity="0.5" />
            <rect x={Number(x) - 7} y="174" width="1.4" height="14" fill="#1c1428" />
            <rect x={Number(x) + 11} y="174" width="1.4" height="14" fill="#1c1428" />
            <circle cx={Number(x) + 3} cy="178" r="1.6" fill={lit} />
          </g>
        ))}
        <path d="M2 150Q75 168 150 160T298 150" fill="none" stroke="#2a1c3a" strokeWidth="0.8" opacity="0.6" />
        {Array.from({ length: 16 }, (_, i) => {
          const t = i / 15;
          const x = 2 + t * 296;
          const y = 150 + Math.sin(t * Math.PI) * 11;
          return <circle key={i} cx={x} cy={y} r="1.4" fill={lit} />;
        })}
        <path d="M0 188H300V200H0z" fill="#241830" opacity="0.7" />
      </>
    );
  },
};

const MAA: Scene = {
  sun: { x: 58, y: 54, r: 14 },
  clouds: [[150, 30, 1.2, 0.8], [250, 52, 1.0, 0.7], [90, 86, 0.8, 0.55]],
  draw: (p, uid) => (
    <>
      <defs>
        <linearGradient id={`${uid}-sea`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#6ec0d8" />
          <stop offset="1" stopColor={p.mid} />
        </linearGradient>
      </defs>
      <rect x="150" y="112" width="150" height="46" fill={`url(#${uid}-sea)`} />
      <rect x="150" y="112" width="150" height="1.4" fill="#fff" opacity="0.5" />
      <path d="M262 112l8-3h12l2 3z" fill={p.far} />
      <rect x="268" y="102" width="1.2" height="10" fill={p.far} />
      <path d="M0 150H300V200H0z" fill={p.ground} />
      <path d="M150 150Q190 146 300 150V158H150z" fill="#bde4ee" opacity="0.75" />
      <path d="M0 192Q80 184 160 190T300 186V200H0z" fill={p.groundDark} opacity="0.55" />
      {[[176, 134, 18], [214, 128, 22], [252, 138, 18], [196, 146, 16], [240, 146, 20]].map(([x, y, w]) => (
        <path key={`${x}-${y}`} d={`M${x} ${y}q${w / 4} -3 ${w / 2} 0t${w / 2} 0`} fill="none" stroke="#fff" strokeWidth="1.2" strokeLinecap="round" opacity="0.8" />
      ))}
      <path d="M118 150L96 200M130 150L146 200M122 150L106 200" stroke={p.stoneLight} strokeWidth="0.8" opacity="0.55" fill="none" />
      {[158, 170, 184, 198].map((y) => (
        <rect key={y} x={116 - (y - 150) * 0.5} y={y} width={22 + (y - 150) * 0.8} height="1.4" fill={p.stoneLight} opacity="0.45" />
      ))}
      <rect x="34" y="112" width="140" height="38" fill={p.stone} />
      <rect x="34" y="112" width="140" height="3" fill={p.stoneLight} />
      <rect x="34" y="146" width="140" height="4" fill={p.stoneDark} />
      {Array.from({ length: 10 }, (_, i) => (
        <path key={i} d={`M${40 + i * 13.4} 140V128a3.5 3.5 0 0 1 7 0V140z`} fill={p.stoneLight} />
      ))}
      {[34, 160].map((x) => (
        <g key={x}>
          <rect x={x} y="100" width="14" height="12" fill={p.stone} />
          <path d={`M${x - 1} 100L${x + 7} 90L${x + 15} 100z`} fill={p.stoneDark} />
        </g>
      ))}
      <rect x="82" y="66" width="34" height="46" fill={p.stone} />
      <rect x="100" y="66" width="16" height="46" fill={p.stoneDark} opacity="0.3" />
      <rect x="80" y="64" width="38" height="4" fill={p.stoneLight} />
      <path d="M80 64L99 42L118 64z" fill={p.stoneDark} />
      <rect x="98" y="28" width="2" height="14" fill={p.stoneDark} />
      <circle cx="99" cy="27" r="1.8" fill={p.accent} />
      <circle cx="99" cy="82" r="9.5" fill={p.stoneLight} stroke={p.stoneDark} strokeWidth="1.4" />
      <path d="M99 82V75.5M99 82l4.4 2.4" stroke={p.stoneDark} strokeWidth="1.3" strokeLinecap="round" />
      {[88, 96, 104].map((x) => (
        <path key={x} d={`M${x} 110V100a2.6 2.6 0 0 1 5.2 0V110z`} fill={p.stoneDark} opacity="0.75" />
      ))}
      <Palm x={236} y={170} s={1.35} lean={-9} leaf={p.leaf} />
      <Palm x={272} y={178} s={1.1} lean={7} leaf={p.leaf} />
      <g transform="translate(196 176)">
        <rect x="-0.7" y="-22" width="1.4" height="24" fill="#5a4a3a" />
        <path d="M-15 -17a15 9 0 0 1 30 0z" fill="#d8523f" />
        <path d="M-5 -17a5 9 0 0 1 10 0z" fill="#fff" />
        <path d="M-15 -17h30" stroke="#8a2e20" strokeWidth="0.8" />
      </g>
    </>
  ),
};

const CCU: Scene = {
  sun: { x: 66, y: 104, r: 19 },
  clouds: [[168, 30, 1.2, 0.5], [250, 54, 1.1, 0.45], [40, 40, 0.9, 0.4]],
  draw: (p, uid) => {
    const steel = p.stone;
    const sag = (x: number) => 60 + 28 * (1 - ((x - 150) / 54) ** 2);
    const leftArm = (x: number) => 130 - ((x - 20) / 76) * 70;
    const rightArm = (x: number) => 130 - ((280 - x) / 76) * 70;
    return (
      <>
        <defs>
          <linearGradient id={`${uid}-river`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#e6a8a0" />
            <stop offset="0.3" stopColor={p.ground} />
            <stop offset="1" stopColor={p.groundDark} />
          </linearGradient>
        </defs>
        <path d="M0 132V116h14V106h10v10h12v-6h8v6h14v10zM230 132V118h10v-8h6v8h12v-14h8v14h10v-6h14v20z" fill={p.far} opacity="0.7" />
        <path d="M120 132v-10l4-6 4 6v10zM172 132v-8l5-7 5 7v8z" fill={p.mid} opacity="0.5" />
        <rect x="0" y="146" width="300" height="54" fill={`url(#${uid}-river)`} />
        {[[40, 150, 56], [48, 156, 40], [54, 162, 28], [58, 169, 20], [52, 176, 30]].map(([x, y, w]) => (
          <rect key={`${x}-${y}`} x={x} y={y} width={w} height="1.8" rx="0.9" fill="#ffe4b8" opacity="0.65" />
        ))}
        <Ripples x={0} y={150} w={270} h={46} seed={9} color="#ffffff" count={20} />
        <path d={`M20 130L96 60M280 130L204 60`} stroke={steel} strokeWidth="2.6" fill="none" />
        <path d="M96 60Q150 112 204 60" stroke={steel} strokeWidth="2.6" fill="none" transform="translate(0 0)" />
        <path d={trussPath(20, 96, leftArm, 130, 12)} stroke={steel} strokeWidth="0.9" fill="none" />
        <path d={trussPath(204, 280, rightArm, 130, 12)} stroke={steel} strokeWidth="0.9" fill="none" />
        <path d={trussPath(96, 204, sag, 130, 16)} stroke={steel} strokeWidth="0.9" fill="none" />
        <path d={`M96 60${Array.from({ length: 17 }, (_, i) => `L${(96 + i * 6.75).toFixed(1)} ${sag(96 + i * 6.75).toFixed(1)}`).join('')}`} stroke={steel} strokeWidth="2.2" fill="none" />
        {[96, 204].map((x) => (
          <g key={x}>
            <path d={`M${x - 7} 132L${x - 3.5} 54h7L${x + 7} 132z`} fill={steel} />
            <path d={`M${x - 5.5} 112L${x + 5.5} 92M${x + 5.5} 112L${x - 5.5} 92M${x - 4.5} 88L${x + 4.5} 70M${x + 4.5} 88L${x - 4.5} 70`} stroke={p.stoneLight} strokeWidth="0.8" opacity="0.7" />
            <rect x={x - 5.5} y="50" width="11" height="5" rx="1.5" fill={steel} />
          </g>
        ))}
        <rect x="0" y="129" width="300" height="5" fill={steel} />
        <path d="M0 134H300" stroke={p.stoneLight} strokeWidth="0.8" opacity="0.5" />
        {Array.from({ length: 38 }, (_, i) => (
          <path key={i} d={`M${i * 8 + 2} 134v4`} stroke={steel} strokeWidth="1" />
        ))}
        {[22, 278].map((x) => (
          <rect key={x} x={x - 5} y="134" width="10" height="16" fill={p.stoneDark} />
        ))}
        {[
          [118, 172],
          [214, 164],
          [160, 186],
        ].map(([x, y]) => (
          <g key={`${x}-${y}`} transform={`translate(${x} ${y})`}>
            <path d="M-13 0Q0 7 13 0L11 -3H-11z" fill="#2a2036" />
            <path d="M-6 -3Q0 -11 6 -3z" fill="#e0643c" />
            <circle cx="-9" cy="-5" r="1.6" fill="#2a2036" />
            <rect x="-10" y="-4" width="2" height="4" fill="#2a2036" />
          </g>
        ))}
        <path d="M0 192Q90 184 180 192T300 188V200H0z" fill="#24304a" opacity="0.5" />
      </>
    );
  },
};

const AMD: Scene = {
  sun: { x: 150, y: 90, r: 26 },
  clouds: [[40, 26, 1.0, 0.5], [262, 36, 1.1, 0.5]],
  draw: (p, uid) => {
    const cells: ReactNode[] = [];
    for (let row = 0; row < 9; row += 1) {
      for (let col = 0; col < 9; col += 1) {
        const cx = 106 + col * 11 + (row % 2 ? 5.5 : 0);
        const cy = 62 + row * 10.5;
        if (cx > 196) continue;
        cells.push(<path key={`${row}-${col}`} d={`M${cx} ${cy - 4.2}L${cx + 3.6} ${cy}L${cx} ${cy + 4.2}L${cx - 3.6} ${cy}z`} fill={p.skyLow} />);
      }
    }
    const kites: Array<[number, number, string, number]> = [
      [38, 62, '#c0362c', -12],
      [262, 56, '#1fa6a0', 14],
      [236, 108, '#ffd75e', -8],
      [58, 112, '#ff5fa8', 10],
    ];
    return (
      <>
        <defs>
          <clipPath id={`${uid}-arch`}>
            <path d="M100 160V92a50 46 0 0 1 100 0V160z" />
          </clipPath>
        </defs>
        <path d="M0 140V128h8v-4h10v4h12v-10h6v10h14v12zM240 140v-12h14v-6h8v6h12v-10h8v10h18v12z" fill={p.far} opacity="0.75" />
        <Minaret cx={30} top={78} base={140} w={4} body={p.mid} trim={p.far} dark={p.groundDark} />
        <Minaret cx={270} top={78} base={140} w={4} body={p.mid} trim={p.far} dark={p.groundDark} />
        <rect x="0" y="160" width="300" height="40" fill={p.ground} />
        <rect x="0" y="160" width="300" height="5" fill={p.groundDark} />
        <rect x="82" y="64" width="10" height="96" fill={p.stone} />
        <rect x="208" y="64" width="10" height="96" fill={p.stone} />
        <rect x="80" y="58" width="14" height="8" rx="2" fill={p.stoneLight} />
        <rect x="206" y="58" width="14" height="8" rx="2" fill={p.stoneLight} />
        <path d="M90 160V90a60 55 0 0 1 120 0V160z" fill={p.stoneDark} />
        <path d="M94 160V91a56 51 0 0 1 112 0V160z" fill={p.stone} />
        <g clipPath={`url(#${uid}-arch)`}>
          <rect x="100" y="40" width="100" height="120" fill={p.stoneDark} />
          <g opacity="0.95">{cells}</g>
          <circle cx="150" cy="104" r="22" fill="none" stroke={p.stoneLight} strokeWidth="1.2" opacity="0.7" />
          <circle cx="150" cy="104" r="11" fill="none" stroke={p.stoneLight} strokeWidth="1" opacity="0.6" />
          <rect x="100" y="140" width="100" height="20" fill={p.stoneDark} />
        </g>
        <path d="M100 160V92a50 46 0 0 1 100 0V160" fill="none" stroke={p.stoneLight} strokeWidth="2.4" />
        <rect x="76" y="160" width="148" height="8" fill={p.stone} />
        <rect x="70" y="168" width="160" height="5" fill={p.stoneDark} />
        {kites.map(([x, y, c, rot]) => (
          <g key={`${x}-${y}`}>
            <path d={`M${x} ${y + 10}Q${x + 14} ${y + 60} ${x < 150 ? 8 : 292} 190`} fill="none" stroke="#fff" strokeWidth="0.6" opacity="0.7" />
            <g transform={`translate(${x} ${y}) rotate(${rot})`}>
              <path d="M0 -11L7 -2L0 11L-7 -2z" fill={c} />
              <path d="M0 -11V11M-7 -2H7" stroke="#fff" strokeWidth="0.7" opacity="0.7" />
              <path d="M0 11l-3 5M0 11l3 5" stroke={c} strokeWidth="1.2" />
            </g>
          </g>
        ))}
        <Tree x={36} y={176} s={1.4} leaf={p.leaf} />
        <Tree x={268} y={178} s={1.5} leaf={p.leaf} />
        <path d="M0 186Q70 178 150 190T300 184V200H0z" fill={p.groundDark} opacity="0.5" />
        <path d="M0 194H300" stroke={p.stoneLight} strokeWidth="1" opacity="0.4" strokeDasharray="6 5" />
      </>
    );
  },
};

const PNQ: Scene = {
  sun: { x: 232, y: 78, r: 12 },
  clouds: [[60, 34, 1.2, 0.75], [168, 46, 0.9, 0.6], [262, 28, 0.9, 0.6]],
  draw: (p, uid) => (
    <>
      <defs>
        <linearGradient id={`${uid}-mist`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" stopOpacity="0" />
          <stop offset="1" stopColor="#fff" stopOpacity="0.65" />
        </linearGradient>
      </defs>
      <path d="M0 120L30 92l24 20 30-34 30 38 28-26 34 30 30-28 28 24 24-16 42 24V150H0z" fill={p.far} opacity="0.8" />
      <path d="M0 134L40 108l32 22 38-30 36 32 34-22 40 26 40-20 40 22V150H0z" fill={p.mid} opacity="0.85" />
      <rect x="0" y="110" width="300" height="46" fill={`url(#${uid}-mist)`} />
      <rect x="0" y="152" width="300" height="48" fill={p.ground} />
      <path d="M0 152H300V160H0z" fill={p.groundDark} opacity="0.5" />
      <path d="M126 156H174L236 200H64z" fill="#c9b48a" opacity="0.9" />
      <path d="M150 156L152 200" stroke="#a98f62" strokeWidth="0.8" opacity="0.5" />
      <rect x="20" y="118" width="260" height="34" fill={p.stone} />
      {[128, 136, 144].map((y) => (
        <rect key={y} x="20" y={y} width="260" height="1" fill={p.stoneDark} opacity="0.3" />
      ))}
      {Array.from({ length: 21 }, (_, i) => (
        <rect key={i} x={24 + i * 12.2} y="112" width="7" height="6" fill={p.stone} />
      ))}
      {[24, 238].map((x) => (
        <g key={x}>
          <rect x={x} y="94" width="38" height="58" fill={p.stoneDark} opacity="0.9" />
          <rect x={x} y="94" width="38" height="58" fill={p.stone} opacity="0.5" />
          {Array.from({ length: 5 }, (_, i) => (
            <rect key={i} x={x + 1 + i * 7.6} y="88" width="5" height="6" fill={p.stoneDark} />
          ))}
          <rect x={x + 16} y="108" width="4" height="14" rx="2" fill="#2a2018" />
        </g>
      ))}
      <rect x="108" y="78" width="84" height="74" fill={p.stoneLight} opacity="0.5" />
      <rect x="108" y="78" width="84" height="74" fill={p.stone} opacity="0.85" />
      <rect x="168" y="78" width="24" height="74" fill={p.stoneDark} opacity="0.4" />
      {Array.from({ length: 8 }, (_, i) => (
        <rect key={i} x={110 + i * 10.4} y="71" width="6.4" height="7" fill={p.stone} />
      ))}
      <path d="M130 152V110Q130 94 150 88Q170 94 170 110V152z" fill="#1f160f" />
      <path d="M132 152V110Q132 96 150 90.5Q168 96 168 110V152z" fill="#4a2f1c" />
      <path d="M150 90V152" stroke="#1f160f" strokeWidth="1.4" />
      {[100, 108, 116, 124, 132, 140, 148].map((y) => (
        <g key={y} fill="#a9b0b8">
          {[136, 142, 157, 163].map((x) => (
            <path key={x} d={`M${x - 1.6} ${y + 2.4}L${x} ${y - 0.8}L${x + 1.6} ${y + 2.4}z`} />
          ))}
        </g>
      ))}
      <path d="M130 110Q130 94 150 88Q170 94 170 110" fill="none" stroke={p.stoneLight} strokeWidth="2.2" />
      {[114, 178].map((x) => (
        <g key={x}>
          <rect x={x} y="96" width="8" height="16" rx="4" fill="#2a2018" />
          <rect x={x - 1.5} y="112" width="11" height="2" fill={p.stoneLight} />
        </g>
      ))}
      <rect x="149.4" y="52" width="1.2" height="20" fill={p.stoneDark} />
      <path d="M150.6 52l14 4-14 4z" fill={p.accent} />
      <g transform="translate(40 156)">
        <rect x="-2" y="-30" width="4" height="30" fill="#4a3426" />
        <circle cx="0" cy="-36" r="18" fill={p.leaf} />
        <circle cx="-14" cy="-28" r="12" fill={p.leaf} />
        <circle cx="14" cy="-28" r="12" fill={p.leaf} />
        {[-14, -4, 8, 16].map((x) => (
          <path key={x} d={`M${x} -22V-6`} stroke="#4a3426" strokeWidth="0.8" />
        ))}
      </g>
      <Tree x={268} y={160} s={1.2} leaf={p.leaf} />
      <Tree x={236} y={166} s={0.8} leaf={p.leaf} />
      {[88, 98].map((x) => (
        <rect key={x} x={x} y="172" width="9" height="5" rx="2.5" fill={p.leaf} opacity="0.9" />
      ))}
    </>
  ),
};

const GOI: Scene = {
  sun: { x: 214, y: 124, r: 17 },
  clouds: [[52, 38, 1.2, 0.4], [238, 48, 1.0, 0.4], [132, 64, 0.8, 0.3]],
  draw: (p, uid) => (
    <>
      <defs>
        <linearGradient id={`${uid}-sea`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#e87c78" />
          <stop offset="0.35" stopColor="#7a4f86" />
          <stop offset="1" stopColor="#3c3f6b" />
        </linearGradient>
        <linearGradient id={`${uid}-sand`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#e6b88a" />
          <stop offset="1" stopColor={p.ground} />
        </linearGradient>
      </defs>
      <rect x="0" y="126" width="300" height="30" fill={`url(#${uid}-sea)`} />
      {[[196, 130, 40], [202, 134, 30], [206, 138, 22], [210, 143, 14]].map(([x, y, w]) => (
        <rect key={`${x}-${y}`} x={x} y={y} width={w} height="1.8" rx="0.9" fill={p.sun} opacity="0.75" />
      ))}
      <path d="M0 150Q34 106 96 112T186 140V156H0z" fill="#355a4a" />
      <path d="M0 156Q34 120 96 124T190 146V156z" fill="#2c4c44" opacity="0.7" />
      <g>
        <path d="M66 114V84h40v30z" fill={p.stone} />
        <rect x="90" y="84" width="16" height="30" fill={p.stoneDark} opacity="0.35" />
        <path d="M70 84L86 70L102 84z" fill={p.stone} />
        <path d="M70 84L86 70L102 84z" fill="none" stroke={p.stoneDark} strokeWidth="0.8" opacity="0.6" />
        <rect x="60" y="66" width="11" height="48" fill={p.stone} />
        <rect x="101" y="66" width="11" height="48" fill={p.stone} />
        <rect x="101" y="66" width="11" height="48" fill={p.stoneDark} opacity="0.25" />
        <path d="M59 66a6.5 6 0 0 1 13 0z" fill={p.accent} />
        <path d="M100 66a6.5 6 0 0 1 13 0z" fill={p.accent} />
        <path d="M65.5 55v6M62.5 58h6M106.5 55v6M103.5 58h6M86 62v6M83 65h6" stroke={p.stoneDark} strokeWidth="1.1" strokeLinecap="round" />
        <path d="M82 114V102a4 4 0 0 1 8 0V114z" fill="#3a2a40" />
        <circle cx="86" cy="90" r="3.2" fill={p.accent} />
        <circle cx="86" cy="90" r="1.4" fill={p.stone} />
        {[64, 105].map((x) => (
          <path key={x} d={`M${x} 98V92a2 2 0 0 1 4 0V98zM${x} 80V74a2 2 0 0 1 4 0V80z`} fill={p.accent} opacity="0.85" />
        ))}
        <rect x="60" y="100" width="52" height="2" fill={p.accent} opacity="0.8" />
        <rect x="74" y="114" width="24" height="3" fill={p.stoneDark} />
      </g>
      <rect x="0" y="152" width="300" height="48" fill={`url(#${uid}-sand)`} />
      <path d="M0 152Q40 158 90 152T190 154T300 152V160Q250 164 190 160T90 160T0 160z" fill="#fff" opacity="0.8" />
      <path d="M0 160Q40 166 90 160T190 162T300 160V166Q250 170 190 166T90 166T0 166z" fill="#fff" opacity="0.35" />
      <path d="M0 186Q80 178 160 188T300 182V200H0z" fill={p.groundDark} opacity="0.45" />
      <Palm x={236} y={178} s={1.45} lean={-10} leaf={p.leaf} />
      <Palm x={268} y={184} s={1.15} lean={8} leaf={p.leaf} />
      <Palm x={34} y={176} s={0.9} lean={6} leaf={p.leaf} />
      <g transform="translate(144 176)">
        <path d="M-22 0Q0 12 22 0L18 -6H-18z" fill="#d8523f" />
        <path d="M-18 -6H18L16 -9H-16z" fill="#ffd75e" />
        <rect x="-1" y="-28" width="2" height="22" fill="#5a4a3a" />
        <path d="M1 -28L14 -12H1z" fill="#fff" opacity="0.9" />
      </g>
      <g transform="translate(58 182)">
        <path d="M-14 -6L0 -18L14 -6z" fill="#8a6a3a" />
        <rect x="-12" y="-6" width="24" height="3" fill="#6a4a2a" />
        <rect x="-11" y="-3" width="1.6" height="10" fill="#5a3a22" />
        <rect x="9.4" y="-3" width="1.6" height="10" fill="#5a3a22" />
      </g>
    </>
  ),
};

const JAI: Scene = {
  sun: { x: 58, y: 54, r: 12 },
  clouds: [[200, 34, 1.3, 0.55], [262, 62, 1.0, 0.5], [120, 24, 0.8, 0.4]],
  draw: (p) => {
    const tiers = [
      { x: 90, w: 120, y: 120, h: 30 },
      { x: 100, w: 100, y: 104, h: 16 },
      { x: 108, w: 84, y: 90, h: 14 },
      { x: 118, w: 64, y: 76, h: 14 },
      { x: 128, w: 44, y: 62, h: 14 },
    ];
    const flags = ['#ffd75e', '#2f9d8f', '#fff0dc', '#c0362c'];
    return (
      <>
        <path d="M0 136L24 116l22 12 24-22 26 18 24-16 28 16 28-22 30 20 24-14 24 16 24-8 26 12V150H0z" fill={p.far} opacity="0.8" />
        <path d="M6 126h8v-5h8v5h8v-5h8v5h8v-5h8v5h8v-5h8v5h8v-5h8v5H6z" fill={p.mid} opacity="0.6" transform="translate(120 -2) scale(0.9)" />
        <path d="M0 146Q60 134 120 144T240 142T300 146V160H0z" fill={p.mid} opacity="0.85" />
        <rect x="0" y="150" width="300" height="50" fill={p.ground} />
        <rect x="0" y="150" width="300" height="5" fill={p.groundDark} opacity="0.6" />
        <rect x="14" y="134" width="76" height="16" fill={p.stone} />
        <rect x="210" y="134" width="76" height="16" fill={p.stone} />
        {Array.from({ length: 6 }, (_, i) => (
          <g key={i}>
            <path d={`M${22 + i * 11.4} 148V142a2.4 2.4 0 0 1 4.8 0V148z`} fill="#7a2f3a" />
            <path d={`M${218 + i * 11.4} 148V142a2.4 2.4 0 0 1 4.8 0V148z`} fill="#7a2f3a" />
          </g>
        ))}
        {tiers.map((t, ti) => {
          const n = Math.floor(t.w / 9);
          const gap = t.w / n;
          return (
            <g key={t.y}>
              <rect x={t.x} y={t.y} width={t.w} height={t.h} fill={p.stone} />
              <rect x={t.x + t.w * 0.66} y={t.y} width={t.w * 0.34} height={t.h} fill={p.stoneDark} opacity="0.28" />
              <rect x={t.x - 2} y={t.y} width={t.w + 4} height="2.4" fill={p.stoneLight} />
              {Array.from({ length: Math.floor(t.w / 7) }, (_, i) => (
                <circle key={i} cx={t.x + 3 + i * 7} cy={t.y - 1.2} r="2.1" fill={p.stoneLight} />
              ))}
              {Array.from({ length: n }, (_, i) => {
                const wx = t.x + gap * i + gap / 2;
                const wh = ti === 0 ? t.h * 0.5 : t.h * 0.58;
                return (
                  <g key={i}>
                    <path d={`M${wx - 2.6} ${t.y + t.h - 2.4}V${t.y + t.h - 2.4 - wh}a2.6 2.6 0 0 1 5.2 0V${t.y + t.h - 2.4}z`} fill="#7a2f3a" />
                    <path d={`M${wx - 1.4} ${t.y + t.h - 2.4}V${t.y + t.h - 2.4 - wh + 1}a1.4 1.4 0 0 1 2.8 0V${t.y + t.h - 2.4}z`} fill="#f7c9a8" opacity="0.6" />
                  </g>
                );
              })}
            </g>
          );
        })}
        {[134, 150, 166].map((x, i) => (
          <g key={x}>
            <rect x={x - 4} y="52" width="8" height="10" fill={p.stone} />
            <path d={`M${x - 5} 52a5 ${i === 1 ? 7 : 5} 0 0 1 10 0z`} fill={p.stoneLight} />
            <rect x={x - 0.5} y={i === 1 ? 38 : 42} width="1" height="6" fill={p.stoneDark} />
          </g>
        ))}
        <path d="M142 150V139a8 8 0 0 1 16 0V150z" fill="#4a1f2e" />
        <path d="M0 126Q150 142 300 124" fill="none" stroke="#fff0dc" strokeWidth="0.7" opacity="0.8" />
        {Array.from({ length: 14 }, (_, i) => {
          const t = (i + 0.5) / 14;
          const x = t * 300;
          const y = 126 + Math.sin(t * Math.PI) * 14 - t * 2;
          return <path key={i} d={`M${x - 4} ${y}L${x + 4} ${y}L${x} ${y + 8}z`} fill={flags[i % 4]} />;
        })}
        <g transform="translate(222 182)">
          <path d="M-18 -6L-14 -16H8L16 -6V2H-18z" fill="#f7c948" />
          <path d="M-14 -16H10L14 -22H-12z" fill="#1c2a3a" />
          <rect x="-10" y="-13" width="14" height="6" rx="1" fill="#9fd6e8" opacity="0.8" />
          <circle cx="-11" cy="3" r="4" fill="#1c2a3a" />
          <circle cx="11" cy="3" r="4" fill="#1c2a3a" />
          <circle cx="-11" cy="3" r="1.4" fill="#cfd8e0" />
          <circle cx="11" cy="3" r="1.4" fill="#cfd8e0" />
        </g>
        <g fill="#3a1c22">
          {[44, 54, 76].map((x) => (
            <g key={x}>
              <circle cx={x} cy="174" r="2.2" />
              <rect x={x - 2} y="176" width="4" height="9" rx="1.8" />
            </g>
          ))}
        </g>
        {[20, 280].map((x) => (
          <g key={x}>
            <rect x={x - 0.8} y="156" width="1.6" height="34" fill="#4a1f2e" />
            <circle cx={x} cy="154" r="3.2" fill="#ffe3a8" />
          </g>
        ))}
      </>
    );
  },
};

const DXB: Scene = {
  sun: { x: 150, y: 142, r: 12 },
  stars: true,
  clouds: [[60, 52, 1.2, 0.14], [240, 68, 1.0, 0.14]],
  draw: (p, uid) => {
    const steps: Array<[number, number]> = [[150, 14], [128, 12], [108, 10.2], [90, 8.6], [74, 7], [60, 5.4], [48, 4], [38, 2.8], [30, 1.6]];
    const cx = 150;
    const right = steps.map(([y, hw], i) => (i === 0 ? `M${cx + hw} ${y}` : `L${cx + hw + 1.6} ${y + 1}L${cx + hw} ${y}`)).join('');
    const left = [...steps].reverse().map(([y, hw]) => `L${cx - hw} ${y}L${cx - hw - 1.6} ${y + 1}`).join('');
    const body = `${right}L${cx + 1} 30L${cx + 0.5} 6L${cx - 0.5} 6L${cx - 1} 30${left}z`;
    const rnd = seeded(77);
    const skyline: ReactNode[] = [];
    let x = 0;
    while (x < 300) {
      const w = 8 + rnd() * 14;
      const h = 22 + rnd() * 54;
      if (x + w < 128 || x > 172) skyline.push(<rect key={x} x={x} y={150 - h} width={w} height={h} fill={p.far} />);
      x += w + 1 + rnd() * 3;
    }
    return (
      <>
        <defs>
          <linearGradient id={`${uid}-tower`} x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor={p.stoneLight} />
            <stop offset="0.55" stopColor={p.stone} />
            <stop offset="1" stopColor={p.stoneDark} />
          </linearGradient>
          <linearGradient id={`${uid}-trail`} x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor="#ff4d4d" stopOpacity="0" />
            <stop offset="0.5" stopColor="#ff4d4d" />
            <stop offset="1" stopColor="#ff4d4d" stopOpacity="0" />
          </linearGradient>
          <linearGradient id={`${uid}-trail2`} x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor="#fff2c4" stopOpacity="0" />
            <stop offset="0.5" stopColor="#fff2c4" />
            <stop offset="1" stopColor="#fff2c4" stopOpacity="0" />
          </linearGradient>
        </defs>
        <g opacity="0.8">{skyline}</g>
        <LitWindows x={0} y={80} w={128} h={70} seed={5} color="#ffd77a" step={5.4} chance={0.3} />
        <LitWindows x={172} y={80} w={128} h={70} seed={8} color="#ffd77a" step={5.4} chance={0.3} />
        <path d="M244 150Q250 108 264 76Q270 112 266 150z" fill={p.mid} />
        <path d="M60 150V96h14V70l8-8 8 8v26h14v54z" fill={p.mid} opacity="0.95" />
        <path d="M206 150V104h12V84l8 6 8-6v20h12v46z" fill={p.mid} opacity="0.95" />
        <LitWindows x={60} y={96} w={36} h={54} seed={12} color="#ffd77a" step={5} chance={0.35} />
        <LitWindows x={206} y={104} w={32} h={46} seed={21} color="#ffd77a" step={5} chance={0.35} />
        <path d={body} fill={`url(#${uid}-tower)`} />
        <path d={`M${cx} 150V30`} stroke="#fff" strokeWidth="0.8" opacity="0.5" />
        {[126, 106, 88, 72, 58].map((y) => (
          <rect key={y} x={cx - 9} y={y} width="18" height="0.8" fill="#fff" opacity="0.35" />
        ))}
        <circle cx={cx} cy="6" r="1.4" fill="#ff5a4a" />
        <rect x="0" y="150" width="300" height="50" fill={p.ground} />
        <rect x="0" y="150" width="300" height="3" fill="#ff9a5c" opacity="0.55" />
        <rect x={cx - 6} y="154" width="12" height="34" fill={p.stone} opacity="0.22" />
        <rect x={cx - 3} y="154" width="6" height="40" fill="#fff" opacity="0.12" />
        {[[10, 160, 90], [30, 166, 120], [0, 172, 150]].map(([x0, y, w]) => (
          <rect key={`r${y}`} x={x0} y={y} width={w} height="2" rx="1" fill={`url(#${uid}-trail)`} />
        ))}
        {[[170, 162, 110], [196, 168, 100], [150, 174, 150]].map(([x0, y, w]) => (
          <rect key={`w${y}`} x={x0} y={y} width={w} height="2" rx="1" fill={`url(#${uid}-trail2)`} />
        ))}
        <rect x="0" y="184" width="300" height="16" fill="#0a1124" opacity="0.7" />
        <Palm x={22} y={190} s={1.3} lean={8} leaf="#0b1428" trunk="#0b1428" />
        <Palm x={282} y={192} s={1.2} lean={-8} leaf="#0b1428" trunk="#0b1428" />
      </>
    );
  },
};

const SIN: Scene = {
  sun: { x: 30, y: 24, r: 0 },
  moon: { x: 262, y: 36, r: 11 },
  stars: true,
  clouds: [[70, 50, 1.2, 0.1], [230, 70, 1.0, 0.1]],
  draw: (p, uid) => {
    const rnd = seeded(31);
    const skyline: ReactNode[] = [];
    let x = 0;
    while (x < 300) {
      const w = 8 + rnd() * 12;
      const h = 24 + rnd() * 40;
      skyline.push(<rect key={x} x={x} y={152 - h} width={w} height={h} fill={p.far} />);
      x += w + 1;
    }
    const bursts: Array<[number, number, string]> = [
      [58, 44, '#ff5fa8'],
      [112, 28, '#ffd75e'],
      [218, 52, '#7fe3d6'],
    ];
    const towerFill = `url(#${uid}-tw)`;
    return (
      <>
        <defs>
          <linearGradient id={`${uid}-tw`} x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor="#8aa6c4" />
            <stop offset="1" stopColor="#3a5576" />
          </linearGradient>
          <linearGradient id={`${uid}-bay`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#13617a" />
            <stop offset="1" stopColor={p.groundDark} />
          </linearGradient>
        </defs>
        {bursts.map(([bx, by, c]) => (
          <g key={`${bx}`} stroke={c} strokeWidth="1.1" strokeLinecap="round" opacity="0.9">
            {Array.from({ length: 12 }, (_, i) => {
              const a = (i / 12) * Math.PI * 2;
              return <path key={i} d={`M${bx + Math.cos(a) * 5} ${by + Math.sin(a) * 5}L${bx + Math.cos(a) * 11} ${by + Math.sin(a) * 11}`} />;
            })}
            <circle cx={bx} cy={by} r="1.6" fill={c} stroke="none" />
          </g>
        ))}
        <g opacity="0.85">{skyline}</g>
        <LitWindows x={0} y={96} w={300} h={56} seed={3} color="#ffe9a8" step={5.2} chance={0.2} />
        <path d="M104 152L112 72H128L124 152z" fill={towerFill} />
        <path d="M141 152V72H159V152z" fill={towerFill} />
        <path d="M196 152L188 72H172L176 152z" fill={towerFill} />
        {[104, 141, 172].map((x0) => (
          <g key={x0} stroke="#ffe9a8" strokeWidth="0.9" opacity="0.38" strokeDasharray="2.2 1.6">
            {Array.from({ length: 16 }, (_, i) => (
              <path key={i} d={`M${x0 + 2} ${78 + i * 4.6}h13`} />
            ))}
          </g>
        ))}
        <path d="M60 68Q150 56 240 66L222 78H92z" fill={p.stone} />
        <path d="M60 68Q150 56 240 66" fill="none" stroke={p.stoneLight} strokeWidth="1.4" />
        <path d="M92 78H222L214 82H100z" fill={p.stoneDark} />
        <path d="M98 66Q150 59 210 65" stroke="#7fe3d6" strokeWidth="1.6" fill="none" opacity="0.95" />
        {[110, 128, 150, 172, 192].map((tx) => (
          <circle key={tx} cx={tx} cy="63" r="1.6" fill={p.leaf} />
        ))}
        <rect x="0" y="152" width="300" height="48" fill={`url(#${uid}-bay)`} />
        {[118, 150, 182].map((rx) => (
          <rect key={rx} x={rx - 5} y="154" width="10" height="38" fill={p.stoneLight} opacity="0.12" />
        ))}
        <Ripples x={0} y={156} w={280} h={40} seed={14} color="#9ff0e6" count={22} />
        {[[40, 160], [74, 170], [226, 164], [260, 176]].map(([lx, ly]) => (
          <rect key={`${lx}`} x={lx} y={ly} width="14" height="1.6" rx="0.8" fill="#ffe9a8" opacity="0.5" />
        ))}
        <g transform="translate(44 152)">
          {[-60, -40, -20, 0, 20, 40, 60].map((a) => (
            <g key={a} transform={`rotate(${a})`}>
              <path d="M0 0C-3.4-8-2.6-15 0-19C2.6-15 3.4-8 0 0z" fill={p.stone} />
              <path d="M0 -2C-1.2 -8 -1 -13 0 -16" stroke="#fff" strokeWidth="0.5" opacity="0.5" fill="none" />
            </g>
          ))}
          <rect x="-12" y="0" width="24" height="3" fill={p.stoneDark} />
        </g>
        {[
          [244, 112],
          [268, 124],
        ].map(([sx, top]) => (
          <g key={`${sx}`}>
            <path d={`M${sx - 2.4} 152L${sx - 1.2} ${top + 8}H${sx + 1.2}L${sx + 2.4} 152z`} fill="#0d3a3a" />
            <path d={`M${sx - 13} ${top}Q${sx} ${top - 8} ${sx + 13} ${top}L${sx + 8} ${top + 8}Q${sx} ${top + 12} ${sx - 8} ${top + 8}z`} fill={p.leaf} />
            <path d={`M${sx - 8} ${top + 8}Q${sx} ${top + 12} ${sx + 8} ${top + 8}`} stroke={p.accent} strokeWidth="1.4" fill="none" />
            {Array.from({ length: 5 }, (_, i) => (
              <circle key={i} cx={sx - 8 + i * 4} cy={top + 3 + (i % 2)} r="0.9" fill={p.accent} />
            ))}
          </g>
        ))}
      </>
    );
  },
};

const LHR: Scene = {
  sun: { x: 212, y: 48, r: 14 },
  clouds: [[60, 34, 1.7, 0.9], [150, 20, 1.4, 0.85], [250, 70, 1.5, 0.85], [100, 70, 1.1, 0.7], [210, 28, 1.3, 0.9]],
  draw: (p, uid) => {
    const chainL = (x: number) => 126 - ((x - 6) / 78) ** 2 * 40;
    const chainR = (x: number) => 126 - ((240 - x) / 64) ** 2 * 40;
    const blue = '#2f6aa3';
    const hangers: ReactNode[] = [];
    for (let x = 12; x < 84; x += 8) hangers.push(<path key={`l${x}`} d={`M${x} ${chainL(x).toFixed(1)}V124`} />);
    for (let x = 184; x < 240; x += 8) hangers.push(<path key={`r${x}`} d={`M${x} ${chainR(x).toFixed(1)}V124`} />);
    const chainPath = (from: number, to: number, f: (x: number) => number) =>
      Array.from({ length: 17 }, (_, i) => {
        const x = from + ((to - from) * i) / 16;
        return `${i === 0 ? 'M' : 'L'}${x.toFixed(1)} ${f(x).toFixed(1)}`;
      }).join('');
    return (
      <>
        <defs>
          <linearGradient id={`${uid}-water`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#7a96b8" />
            <stop offset="1" stopColor={p.groundDark} />
          </linearGradient>
        </defs>
        <path d="M0 138V118h10V108h8v10h10v-6h8v6h12v10zM130 138v-10h8v-14l4-8 4 8v14h8v10zM178 138v-6h16v-10h10v10h24v6z" fill={p.far} opacity="0.55" />
        <path d="M222 138V112l8-6 8 6v26zM240 138V118h14v20z" fill={p.far} opacity="0.5" />
        <g>
          <rect x="251" y="74" width="16" height="64" fill={p.stone} />
          <rect x="259" y="74" width="8" height="64" fill={p.stoneDark} opacity="0.3" />
          <rect x="249" y="48" width="20" height="26" fill={p.stoneLight} />
          <circle cx="259" cy="60" r="7.5" fill="#fff6d8" stroke={p.stoneDark} strokeWidth="1.2" />
          <path d="M259 60V54.4M259 60l3.6 2" stroke={p.stoneDark} strokeWidth="1.1" strokeLinecap="round" />
          <rect x="252" y="36" width="14" height="12" fill={p.stone} />
          <path d="M251 36L259 8L267 36z" fill="#59687e" />
          <rect x="258.4" y="2" width="1.2" height="8" fill={p.stoneDark} />
          {[249, 267].map((x) => (
            <path key={x} d={`M${x - 1.5} 48L${x + 1.5} 36L${x + 4.5} 48z`} fill="#59687e" />
          ))}
        </g>
        <rect x="0" y="138" width="300" height="62" fill={`url(#${uid}-water)`} />
        <Ripples x={0} y={142} w={280} h={52} seed={20} color="#ffffff" count={22} />
        <path d="M190 140h40l-6 5h-30z" fill="#fff" opacity="0.5" />
        <path d={chainPath(6, 84, chainL)} stroke={blue} strokeWidth="2.4" fill="none" />
        <path d={chainPath(176, 240, chainR)} stroke={blue} strokeWidth="2.4" fill="none" />
        <g stroke={blue} strokeWidth="0.9">{hangers}</g>
        <rect x="0" y="123" width="244" height="4" fill="#25588a" />
        <rect x="108" y="122" width="44" height="5" fill="#25588a" />
        <rect x="108" y="80" width="44" height="8" fill={blue} />
        <path d="M108 88L116 80M116 88L124 80M124 88L132 80M132 88L140 80M140 88L148 80" stroke="#fff" strokeWidth="0.8" opacity="0.8" />
        {[84, 152].map((x) => (
          <g key={x}>
            <rect x={x} y="70" width="24" height="68" fill={p.stone} />
            <rect x={x + 14} y="70" width="10" height="68" fill={p.stoneDark} opacity="0.3" />
            <rect x={x - 2} y="66" width="28" height="5" fill={p.stoneLight} />
            <path d={`M${x} 66L${x + 12} 44L${x + 24} 66z`} fill="#59687e" />
            <rect x={x + 11.4} y="36" width="1.2" height="9" fill={p.stoneDark} />
            {[x - 1, x + 21].map((px) => (
              <path key={px} d={`M${px - 0.5} 66L${px + 2} 52L${px + 4.5} 66z`} fill="#59687e" />
            ))}
            {[96, 108].map((wy) => (
              <g key={wy}>
                <path d={`M${x + 4} ${wy + 8}V${wy + 2}a3 3 0 0 1 6 0V${wy + 8}z`} fill={p.stoneDark} />
                <path d={`M${x + 14} ${wy + 8}V${wy + 2}a3 3 0 0 1 6 0V${wy + 8}z`} fill={p.stoneDark} />
              </g>
            ))}
            <path d={`M${x + 8} 138V126a4 4 0 0 1 8 0V138z`} fill={p.stoneDark} opacity="0.6" />
            <rect x={x + 6} y="74" width="12" height="9" fill={p.stoneLight} opacity="0.7" />
          </g>
        ))}
        <g transform="translate(34 111)">
          <rect x="0" y="0" width="22" height="10.5" rx="2" fill={p.accent} />
          <rect x="0" y="5.4" width="22" height="1" fill="#fff" opacity="0.35" />
          {[2, 7.4, 12.8, 18].map((wx) => (
            <rect key={wx} x={wx} y="1.8" width="3" height="2.6" rx="0.6" fill="#ffe9b0" />
          ))}
          <rect x="0" y="-9" width="22" height="9.5" rx="2" fill={p.accent} />
          {[2, 7.4, 12.8, 18].map((wx) => (
            <rect key={wx} x={wx} y="-7" width="3" height="3" rx="0.6" fill="#ffe9b0" />
          ))}
          <circle cx="5" cy="11" r="2.4" fill="#1c1c24" />
          <circle cx="17" cy="11" r="2.4" fill="#1c1c24" />
        </g>
        <path d="M0 140H300" stroke="#fff" strokeWidth="0.8" opacity="0.4" />
        <path d="M0 190Q90 182 170 190T300 186V200H0z" fill={p.groundDark} opacity="0.5" />
      </>
    );
  },
};

export const SCENES: Record<string, Scene> = { DEL, BOM, BLR, HYD, MAA, CCU, AMD, PNQ, GOI, JAI, DXB, SIN, LHR };
