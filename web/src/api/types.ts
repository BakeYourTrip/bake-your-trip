export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface Segment {
  segId: number;
  segNo: number;
  carrier: string;
  flightNo: string;
  from: string;
  to: string;
  departure: string;
  arrival: string;
  fareBasis: string;
  cabin: string;
  baseFare: string;
  tax: string;
  status: string;
  ticketNo: string | null;
}

export interface Booking {
  pnr: string;
  corpCd: string | null;
  paxId: number;
  status: string;
  statusText: string;
  channel: string;
  totalAmount: string;
  convenienceFee: string;
  createdAt: string;
  /** Present on a single booking; list responses may leave it out. */
  segments?: Segment[];
}

export interface Traveller {
  paxId: number;
  firstName: string;
  lastName: string;
  email: string;
  mobile: string | null;
  corpCd: string | null;
}

export interface FlightStatus {
  statusCd: string;
  delayMin: number;
  updatedAt: string | null;
}

export interface SegmentRefund {
  rfndRef: string;
  status: string;
  amount: string;
  requestedAt: string | null;
}

export interface TripSegment {
  segId: number;
  segNo: number;
  carrier: string;
  flightNo: string;
  from: string;
  to: string;
  departure: string;
  arrival: string;
  cabin: string;
  status: string;
  flightStatus: FlightStatus | null;
  latestRefund: SegmentRefund | null;
}

export interface Trip {
  pnr: string;
  corpCd: string | null;
  status: string;
  statusText: string;
  segments: TripSegment[];
}

export interface Refund {
  rfndRef: string;
  pnr: string;
  corpCd: string | null;
  segIds: number[] | string;
  requestedAmount: string;
  penaltyAmount: string;
  status: string;
  reason: string;
  requestedBy: string;
  requestedAt: string;
}

export interface AppParam {
  name: string;
  value: string | null;
  updatedBy: string | null;
  updatedAt: string | null;
}

export interface AskAnswer {
  answer: string;
  source: string;
  matchedId: number | null;
}

export interface BookingFilters {
  corpCd?: string;
  paxId?: string;
  status?: string;
  fromDate?: string;
  toDate?: string;
}
