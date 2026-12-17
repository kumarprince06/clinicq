/**
 * The single API client.
 * - Unwraps our ApiResponse envelope and returns only `data`.
 * - Turns every failure into one ApiError type.
 * - Keeps the access token in memory only (never localStorage).
 * - On a 401, refreshes once (shared by all waiting requests) and retries.
 */

const BASE = '/api/v1'

export const SESSION_EXPIRED = 'Your login has expired. Please log in again.'
const OFFLINE = "Can't reach ClinicQ. Check your internet connection and try again."
const UNKNOWN = 'Something went wrong. Please try again.'

export type FieldError = { field: string; message: string }

type Envelope<T> = {
  success: boolean
  message: string | null
  data: T
  errors: FieldError[] | null
  timestamp: string
}

export class ApiError extends Error {
  readonly status: number // 0 = network error
  readonly fieldErrors: FieldError[]

  constructor(status: number, message: string, fieldErrors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

// ---- Access token: memory only -------------------------------------------

let accessToken: string | null = null
let onSessionExpired: () => void = () => {}

export function setAccessToken(token: string | null) {
  accessToken = token
}

/** The auth layer registers what to do when the session can't be renewed. */
export function setSessionExpiredHandler(handler: () => void) {
  onSessionExpired = handler
}

// ---- Refresh: one request at a time --------------------------------------

let refreshing: Promise<boolean> | null = null

/** Asks the server for a new access token using the HttpOnly refresh cookie. */
export function refreshSession(): Promise<boolean> {
  // If a refresh is already running, every caller waits for that same one.
  refreshing ??= (async () => {
    try {
      const res = await fetch(`${BASE}/auth/refresh`, { method: 'POST' })
      if (!res.ok) return false
      const body = (await res.json()) as Envelope<{ accessToken: string }>
      accessToken = body.data.accessToken
      return true
    } catch {
      return false
    } finally {
      refreshing = null
    }
  })()
  return refreshing
}

// ---- Requests -------------------------------------------------------------

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

type RequestOptions = {
  body?: unknown
  /** false for login, signup etc.: a 401 there means "wrong password", not "token expired". */
  retryOn401?: boolean
}

async function send(method: Method, path: string, body: unknown): Promise<Response> {
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`

  try {
    return await fetch(`${BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, OFFLINE) // fetch only throws when there's no response at all
  }
}

async function request<T>(method: Method, path: string, options: RequestOptions = {}): Promise<T> {
  const { body, retryOn401 = true } = options

  let res = await send(method, path, body)

  if (res.status === 401 && retryOn401) {
    if (await refreshSession()) {
      res = await send(method, path, body)
    } else {
      accessToken = null
      onSessionExpired()
      throw new ApiError(401, SESSION_EXPIRED)
    }
  }

  return parse<T>(res)
}

async function parse<T>(res: Response): Promise<T> {
  if (res.status === 204) return undefined as T

  let envelope: Envelope<T> | null = null
  try {
    envelope = (await res.json()) as Envelope<T>
  } catch {
    // Not JSON (e.g. a proxy error page). Handled below.
  }

  if (!res.ok || !envelope?.success) {
    throw new ApiError(res.status, envelope?.message ?? UNKNOWN, envelope?.errors ?? [])
  }
  return envelope.data
}

export const api = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T>(path: string, body?: unknown, options?: Omit<RequestOptions, 'body'>) =>
    request<T>('POST', path, { ...options, body }),
  put: <T>(path: string, body?: unknown) => request<T>('PUT', path, { body }),
  patch: <T>(path: string, body?: unknown) => request<T>('PATCH', path, { body }),
  delete: <T = void>(path: string) => request<T>('DELETE', path),
}