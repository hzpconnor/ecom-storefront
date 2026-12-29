import type { Problem } from './types';

/**
 * Client of the storefront BFF. Every call uses a relative path under /api/shop, so the browser
 * sends the ECOM_SESSION cookie. State changing requests carry the value of the readable XSRF-TOKEN
 * cookie in the X-XSRF-TOKEN header.
 */

const BASE_PATH = '/api/shop';
const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly problem?: Problem;

  constructor(status: number, code: string, message: string, problem?: Problem) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.problem = problem;
  }
}

export function readCookie(name: string): string | null {
  const match = document.cookie
    .split(';')
    .map((part) => part.trim())
    .find((part) => part.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.substring(name.length + 1)) : null;
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body !== undefined && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const csrfToken = readCookie(CSRF_COOKIE);
  if (csrfToken) {
    headers.set(CSRF_HEADER, csrfToken);
  }
  const response = await fetch(BASE_PATH + path, {
    ...init,
    headers,
    credentials: 'same-origin'
  });
  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  const body = text.length > 0 ? safeParse(text) : undefined;
  if (!response.ok) {
    const problem = body as Problem | undefined;
    const code = problem?.code ?? 'HTTP_' + response.status;
    const message = problem?.detail ?? problem?.title ?? `Request failed with status ${response.status}`;
    throw new ApiError(response.status, code, message, problem);
  }
  return body as T;
}

function safeParse(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return undefined;
  }
}

export const api = {
  get: <T>(path: string) => request<T>(path, { method: 'GET' }),
  post: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, {
      method: 'POST',
      body: body === undefined ? undefined : JSON.stringify(body),
      headers
    }),
  put: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, {
      method: 'PUT',
      body: body === undefined ? undefined : JSON.stringify(body),
      headers
    }),
  del: <T>(path: string) => request<T>(path, { method: 'DELETE' })
};

/** Formats integer minor units, for example 499900 -> CNY 4,999.00. */
export function formatMoney(cents: number | null | undefined, currency = 'CNY'): string {
  if (cents === null || cents === undefined) {
    return '-';
  }
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2
  }).format(cents / 100);
}

export function formatDate(value?: string): string {
  if (!value) {
    return '-';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function specsLabel(specs?: Record<string, string>): string {
  if (!specs) {
    return '';
  }
  return Object.entries(specs)
    .map(([key, value]) => `${key}: ${value}`)
    .join(' / ');
}
