export type UserRole = 'ADMIN' | 'EMPLOYEE';

export interface AuthUser {
  userId: string;
  displayName: string;
  role: UserRole;
}

export interface StaffUser extends AuthUser {
  id: number;
  active: boolean;
  createdAt: string;
}

export interface AttendanceRecord {
  id: number;
  userId: string;
  displayName: string;
  checkedInAt: string;
  checkedOutAt: string | null;
}

interface CsrfResponse {
  token: string;
}

export class ApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'ApiError';
  }
}

async function csrfToken(): Promise<string> {
  const response = await fetch('/api/auth/csrf');
  if (!response.ok) {
    throw new ApiError('Unable to prepare a secure request. Please reload and try again.', response.status);
  }
  const body = (await response.json()) as CsrfResponse;
  return body.token;
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase();
  const headers = new Headers(init.headers);
  if (init.body && !(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    headers.set('X-XSRF-TOKEN', await csrfToken());
  }

  const response = await fetch(path, { ...init, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const error = (await response.json()) as { message?: string; detail?: string };
      message = error.message ?? error.detail ?? message;
    } catch {
      message = response.statusText || message;
    }
    throw new ApiError(message, response.status);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function jsonBody(value: unknown): string {
  return JSON.stringify(value);
}
