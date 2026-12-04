export interface Airport {
  code: string;
  city: string;
  international: boolean;
}

export const AIRPORTS: Airport[] = [
  { code: 'DEL', city: 'Delhi', international: false },
  { code: 'BOM', city: 'Mumbai', international: false },
  { code: 'BLR', city: 'Bengaluru', international: false },
  { code: 'HYD', city: 'Hyderabad', international: false },
  { code: 'MAA', city: 'Chennai', international: false },
  { code: 'CCU', city: 'Kolkata', international: false },
  { code: 'AMD', city: 'Ahmedabad', international: false },
  { code: 'PNQ', city: 'Pune', international: false },
  { code: 'GOI', city: 'Goa', international: false },
  { code: 'JAI', city: 'Jaipur', international: false },
  { code: 'DXB', city: 'Dubai', international: true },
  { code: 'SIN', city: 'Singapore', international: true },
  { code: 'LHR', city: 'London', international: true },
];

export function airportLabel(code: string): string {
  const airport = AIRPORTS.find((a) => a.code === code);
  return airport ? `${airport.city} (${airport.code})` : code;
}

export function cityName(code: string): string {
  return AIRPORTS.find((a) => a.code === code)?.city ?? code;
}

export function isInternational(from: string, to: string): boolean {
  return [from, to].some((code) => AIRPORTS.find((a) => a.code === code)?.international);
}
