export interface AirlineMeta {
  code: string;
  name: string;
  /** Brand colour; at least 4.5:1 against white so it can colour text. */
  color: string;
  /** A softer tint of the brand colour for backgrounds behind navy text. */
  tint: string;
}

/** The five airline partners. Names and codes match what the flight search returns. */
export const AIRLINES: AirlineMeta[] = [
  { code: 'Z1', name: 'Zephyr Air', color: '#1d4f91', tint: '#e3ecf8' },
  { code: 'Z2', name: 'Sparrow Jet', color: '#b24a12', tint: '#fbe9dc' },
  { code: 'Z3', name: 'Monsoon Airways', color: '#4b3fa0', tint: '#e9e6f8' },
  { code: 'Z4', name: 'Himal Connect', color: '#9b2c6e', tint: '#f7e4ef' },
  { code: 'Z5', name: 'Coastline Air', color: '#0a7474', tint: '#dff2f1' },
];

const FALLBACK: AirlineMeta = { code: '', name: 'Airline', color: '#12263f', tint: '#e7eaee' };

export function airlineMeta(code: string, name?: string): AirlineMeta {
  const found = AIRLINES.find((a) => a.code === code);
  if (found) return found;
  return { ...FALLBACK, code, name: name ?? (code || FALLBACK.name) };
}
