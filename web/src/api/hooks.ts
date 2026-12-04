import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import type { AppParam, AskAnswer, Booking, BookingFilters, Page, Refund, Traveller, Trip } from './types';

export function useBookings(filters: BookingFilters, page: number, size = 20, enabled = true) {
  return useQuery({
    queryKey: ['bookings', filters, page, size],
    queryFn: () => api.get<Page<Booking>>('/api/v2/bookings', { ...filters, page, size }),
    placeholderData: keepPreviousData,
    enabled,
  });
}

export function useBooking(pnr: string | undefined) {
  return useQuery({
    queryKey: ['booking', pnr],
    queryFn: () => api.get<Booking>(`/api/v2/bookings/${encodeURIComponent(pnr ?? '')}`),
    enabled: !!pnr,
    retry: false,
  });
}

export function useTrip(pnr: string | undefined) {
  return useQuery({
    queryKey: ['trip', pnr],
    queryFn: () => api.get<Trip>(`/api/v2/trips/${encodeURIComponent(pnr ?? '')}`),
    enabled: !!pnr,
    retry: false,
  });
}

export function useTraveller(paxId: number | undefined) {
  return useQuery({
    queryKey: ['traveller', paxId],
    queryFn: () => api.get<Traveller>(`/api/v2/travellers/${paxId}`),
    enabled: paxId !== undefined,
    retry: false,
  });
}

/** The lookup may answer with a page, a bare list or a single traveller; all three read the same. */
function toTravellers(body: unknown): Traveller[] {
  if (Array.isArray(body)) return body as Traveller[];
  if (body && typeof body === 'object') {
    const obj = body as { items?: unknown };
    if (Array.isArray(obj.items)) return obj.items as Traveller[];
    if ('paxId' in obj) return [obj as Traveller];
  }
  return [];
}

export function useTravellerSearch(email: string) {
  return useQuery({
    queryKey: ['travellers', email],
    queryFn: async () => toTravellers(await api.get<unknown>('/api/v2/travellers', { email })),
    enabled: email.length > 0,
    retry: false,
  });
}

export function useRefunds(status: string, page: number, size = 20) {
  return useQuery({
    queryKey: ['refunds', status, page, size],
    queryFn: () => api.get<Page<Refund>>('/api/v2/refunds', { status, page, size }),
    placeholderData: keepPreviousData,
  });
}

export function useRefundDecision() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ rfndRef, decision }: { rfndRef: string; decision: 'approve' | 'reject' }) =>
      api.post<Refund>(`/api/v2/refunds/${encodeURIComponent(rfndRef)}/${decision}`, {}),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['refunds'] }),
  });
}

export function useAppParams() {
  return useQuery({
    queryKey: ['params'],
    queryFn: () => api.get<AppParam[]>('/api/v2/admin/params'),
  });
}

export function useSaveParam() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ name, value }: { name: string; value: string }) =>
      api.put<AppParam>(`/api/v2/admin/params/${encodeURIComponent(name)}`, { value }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['params'] }),
  });
}

export function useAsk() {
  return useMutation({
    mutationFn: (body: { question: string; sessionId: string; pnr?: string }) =>
      api.post<AskAnswer>('/api/v1/askbyt', body),
  });
}
