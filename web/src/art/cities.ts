import { AIRPORTS } from '../lib/airports';

export type TimeOfDay = 'dawn' | 'morning' | 'day' | 'sunset' | 'dusk' | 'night';

export interface CityPalette {
  skyTop: string;
  skyMid: string;
  skyLow: string;
  sun: string;
  glow: string;
  /** Farthest silhouettes. */
  far: string;
  mid: string;
  ground: string;
  groundDark: string;
  /** Landmark body, its shaded side and its lit trim. */
  stone: string;
  stoneDark: string;
  stoneLight: string;
  accent: string;
  leaf: string;
}

export interface CityMeta {
  code: string;
  city: string;
  country: string;
  /** One short line about the city. */
  tagline: string;
  /** What the postcard shows. */
  landmark: string;
  timeOfDay: TimeOfDay;
  palette: CityPalette;
}

const COUNTRY: Record<string, string> = { DXB: 'United Arab Emirates', SIN: 'Singapore', LHR: 'United Kingdom' };

const DETAILS: Record<string, { tagline: string; landmark: string; timeOfDay: TimeOfDay; palette: CityPalette }> = {
  DEL: {
    tagline: 'Wide boulevards and old stone gates.',
    landmark: 'India Gate',
    timeOfDay: 'sunset',
    palette: { skyTop: '#4d3472', skyMid: '#e0675a', skyLow: '#ffc88c', sun: '#fff0b8', glow: '#ffb566', far: '#8a4a63', mid: '#5f3a4f', ground: '#3e5a3c', groundDark: '#2a4130', stone: '#d9a06a', stoneDark: '#b57a4a', stoneLight: '#f3c995', accent: '#b5533f', leaf: '#2f5a37' },
  },
  BOM: {
    tagline: 'Sea air and a famous waterfront.',
    landmark: 'Gateway of India',
    timeOfDay: 'sunset',
    palette: { skyTop: '#2a3768', skyMid: '#e0636e', skyLow: '#ffbb7a', sun: '#fff1c2', glow: '#ff9d6a', far: '#6d4767', mid: '#473a5e', ground: '#1f5d70', groundDark: '#15405a', stone: '#d29a58', stoneDark: '#a56f3a', stoneLight: '#f0c488', accent: '#f4a259', leaf: '#2b5a45' },
  },
  BLR: {
    tagline: 'Tree-lined streets and a granite landmark.',
    landmark: 'Vidhana Soudha',
    timeOfDay: 'day',
    palette: { skyTop: '#3f95d6', skyMid: '#8ac9ee', skyLow: '#dcf3fb', sun: '#fffbe0', glow: '#ffffff', far: '#7fb39a', mid: '#4f8f6e', ground: '#5aa05a', groundDark: '#3a7a45', stone: '#cdbba8', stoneDark: '#a18f7c', stoneLight: '#efe4d6', accent: '#e8523a', leaf: '#2f7a46' },
  },
  HYD: {
    tagline: 'Four minarets in the old city.',
    landmark: 'Charminar',
    timeOfDay: 'dusk',
    palette: { skyTop: '#241f55', skyMid: '#74559f', skyLow: '#f2a4a0', sun: '#fff5d0', glow: '#ffd7a0', far: '#4e3d78', mid: '#3a2f62', ground: '#3b2b45', groundDark: '#271c33', stone: '#ead6b8', stoneDark: '#c0a380', stoneLight: '#fff0d6', accent: '#ffd75e', leaf: '#35564a' },
  },
  MAA: {
    tagline: 'A long beach, old railways and filter coffee.',
    landmark: 'Chennai Central and Marina beach',
    timeOfDay: 'morning',
    palette: { skyTop: '#2f9ad6', skyMid: '#8fd0ee', skyLow: '#ffe6b8', sun: '#fffbe3', glow: '#fff0c0', far: '#76b6c8', mid: '#3f93aa', ground: '#e9cf9b', groundDark: '#d2b27a', stone: '#b8503b', stoneDark: '#8f3a2c', stoneLight: '#f0dcc0', accent: '#ffd75e', leaf: '#2e7d4f' },
  },
  CCU: {
    tagline: 'River, bridge and bookshops.',
    landmark: 'Howrah Bridge',
    timeOfDay: 'dawn',
    palette: { skyTop: '#7f94bd', skyMid: '#f1b2a6', skyLow: '#ffe3ba', sun: '#fff7dc', glow: '#ffe0b0', far: '#9a8fa8', mid: '#6d6486', ground: '#566a8c', groundDark: '#3e4f70', stone: '#2c3a52', stoneDark: '#1d2840', stoneLight: '#5d6f8f', accent: '#f4a259', leaf: '#3f6a52' },
  },
  AMD: {
    tagline: 'Carved stone windows and river walks.',
    landmark: 'A stone jali window',
    timeOfDay: 'day',
    palette: { skyTop: '#f09a55', skyMid: '#f8c07a', skyLow: '#ffe8b8', sun: '#fffbe6', glow: '#fff1c0', far: '#d79a64', mid: '#b97a4c', ground: '#9a6a46', groundDark: '#6f4a33', stone: '#d99a58', stoneDark: '#a8683a', stoneLight: '#f4c78a', accent: '#c0362c', leaf: '#4c7a45' },
  },
  PNQ: {
    tagline: 'Old forts, hill breezes and new cafes.',
    landmark: 'Shaniwar Wada gate',
    timeOfDay: 'dawn',
    palette: { skyTop: '#5f90a8', skyMid: '#b9d3c9', skyLow: '#f8e6bd', sun: '#fffbe3', glow: '#fff0c4', far: '#8fb3a6', mid: '#5f9484', ground: '#6e8f55', groundDark: '#4d6e3f', stone: '#8d7a68', stoneDark: '#68574a', stoneLight: '#b8a48e', accent: '#f08a24', leaf: '#3b6e3e' },
  },
  GOI: {
    tagline: 'Beaches, palms and white churches.',
    landmark: 'A Goan church and beach',
    timeOfDay: 'sunset',
    palette: { skyTop: '#3a3a78', skyMid: '#f2704f', skyLow: '#ffd08a', sun: '#fff0c0', glow: '#ff9e6a', far: '#6b4a6d', mid: '#3c3f6b', ground: '#f0cf98', groundDark: '#d9b27a', stone: '#fbf6ea', stoneDark: '#d9cfba', stoneLight: '#ffffff', accent: '#2f6fb5', leaf: '#256b4a' },
  },
  JAI: {
    tagline: 'The pink city and its palace of winds.',
    landmark: 'Hawa Mahal',
    timeOfDay: 'morning',
    palette: { skyTop: '#d46b8e', skyMid: '#f5a29b', skyLow: '#ffdcb2', sun: '#fff6d2', glow: '#ffe0b0', far: '#c4788a', mid: '#a85a72', ground: '#a8574f', groundDark: '#7e3f3d', stone: '#e68c84', stoneDark: '#c0645f', stoneLight: '#ffd9c2', accent: '#fff0dc', leaf: '#4d7a4a' },
  },
  DXB: {
    tagline: 'A desert skyline and the tallest tower.',
    landmark: 'Burj Khalifa',
    timeOfDay: 'dusk',
    palette: { skyTop: '#0e1a3a', skyMid: '#4c3b7c', skyLow: '#ff9a5c', sun: '#ffd9a0', glow: '#ff9a5c', far: '#2c2f5a', mid: '#1c2347', ground: '#121a33', groundDark: '#0a1124', stone: '#bcd0e6', stoneDark: '#7f97b8', stoneLight: '#f0f6ff', accent: '#ffd75e', leaf: '#16334a' },
  },
  SIN: {
    tagline: 'Harbour skyline and rooftop views.',
    landmark: 'Marina Bay Sands and the Supertrees',
    timeOfDay: 'night',
    palette: { skyTop: '#07142b', skyMid: '#0d4458', skyLow: '#1fa6a0', sun: '#f4f1d6', glow: '#7fe3d6', far: '#12384d', mid: '#0c2a3d', ground: '#0a2438', groundDark: '#061a2b', stone: '#b9cde0', stoneDark: '#6f8aa6', stoneLight: '#eaf3fb', accent: '#ff5fa8', leaf: '#1bbf8a' },
  },
  LHR: {
    tagline: 'River, bridges and a famous clock.',
    landmark: 'Tower Bridge and Big Ben',
    timeOfDay: 'day',
    palette: { skyTop: '#6f88ad', skyMid: '#b2c4da', skyLow: '#f3e7d2', sun: '#fffbe8', glow: '#fff4d6', far: '#9aa8bb', mid: '#7a8aa3', ground: '#46668a', groundDark: '#324d70', stone: '#bba98e', stoneDark: '#8d7d66', stoneLight: '#e8dcc6', accent: '#d8352a', leaf: '#4f7a52' },
  },
};

const CACHE: Record<string, CityMeta> = {};

for (const airport of AIRPORTS) {
  const d = DETAILS[airport.code];
  CACHE[airport.code] = {
    code: airport.code,
    city: airport.city,
    country: COUNTRY[airport.code] ?? 'India',
    tagline: d.tagline,
    landmark: d.landmark,
    timeOfDay: d.timeOfDay,
    palette: d.palette,
  };
}

/** Name, country, tagline and palette for an airport. Built once; unknown codes get a neutral entry. */
export function cityMeta(code: string): CityMeta {
  const hit = CACHE[code];
  if (hit) return hit;
  const neutral: CityMeta = { ...CACHE.DEL, code, city: code, country: '', tagline: '', landmark: '' };
  CACHE[code] = neutral;
  return neutral;
}

export const CITY_CODES = AIRPORTS.map((a) => a.code);
