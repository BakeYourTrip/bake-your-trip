import type { Booking, Refund, Segment, Trip } from '../api/types';

export function segment(overrides: Partial<Segment> = {}): Segment {
  return {
    segId: 550901,
    segNo: 1,
    carrier: 'Z1',
    flightNo: 'Z1 412',
    from: 'DEL',
    to: 'BOM',
    departure: '2026-12-04T07:10:00+05:30',
    arrival: '2026-12-04T09:20:00+05:30',
    fareBasis: 'YFLX',
    cabin: 'Y',
    baseFare: '8200.00',
    tax: '1250.00',
    status: 'HK',
    ticketNo: '9012345678901',
    ...overrides,
  };
}

export function booking(overrides: Partial<Booking> = {}): Booking {
  return {
    pnr: 'K7Q2ZP',
    corpCd: 'MRDN',
    paxId: 100231,
    status: 'HK',
    statusText: 'Confirmed',
    channel: 'CORP',
    totalAmount: '18450.00',
    convenienceFee: '350.00',
    createdAt: '2026-11-02T10:14:05+05:30',
    segments: [segment()],
    ...overrides,
  };
}

export function trip(overrides: Partial<Trip> = {}): Trip {
  return {
    pnr: 'K7Q2ZP',
    corpCd: 'MRDN',
    status: 'HK',
    statusText: 'Confirmed',
    segments: [
      {
        segId: 550901,
        segNo: 1,
        carrier: 'Z1',
        flightNo: 'Z1 412',
        from: 'DEL',
        to: 'BOM',
        departure: '2026-12-04T07:10:00+05:30',
        arrival: '2026-12-04T09:20:00+05:30',
        cabin: 'Y',
        status: 'HK',
        flightStatus: { statusCd: 'DLY', delayMin: 45, updatedAt: '2026-12-04T05:40:00+05:30' },
        latestRefund: { rfndRef: 'RF00048213', status: 'P', amount: '8620.00', requestedAt: '2026-12-03T11:00:00+05:30' },
      },
    ],
    ...overrides,
  };
}

export function refund(overrides: Partial<Refund> = {}): Refund {
  return {
    rfndRef: 'RF00048213',
    pnr: 'K7Q2ZP',
    corpCd: 'MRDN',
    segIds: [550901],
    requestedAmount: '8620.00',
    penaltyAmount: '830.00',
    status: 'P',
    reason: 'VOL',
    requestedBy: 'desk',
    requestedAt: '2026-12-03T11:00:00+05:30',
    ...overrides,
  };
}

export function page<T>(items: T[], size = 20) {
  return { items, page: 0, size, total: items.length };
}
