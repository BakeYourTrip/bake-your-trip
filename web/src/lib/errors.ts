import { ApiError } from '../api/client';

const BY_STATUS: Record<number, string> = {
  0: 'The server could not be reached. Check your connection and try again.',
  403: 'Your account does not have access to this.',
  404: 'That could not be found, or it is not yours to see.',
};

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.detail) return error.detail;
    return BY_STATUS[error.status] ?? error.title;
  }
  return 'Something went wrong. Try again.';
}

/** Errors the person fixes by changing what they asked for, not by repeating the request. */
export function canRetry(error: unknown): boolean {
  return !(error instanceof ApiError && error.status >= 400 && error.status < 500 && error.status !== 408 && error.status !== 429);
}
