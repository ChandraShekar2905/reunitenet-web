// The one way the app talks to the backend.

export const API_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

/** An HTTP error, with the backend's problem-details "detail" as the message. status 0 = server unreachable. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

// Set synchronously by AuthProvider (on load, login and logout), so the very first request already has it.
let token: string | null = null
let onUnauthorized: () => void = () => {}

export function setApiToken(value: string | null) {
  token = value
}

export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

interface Options {
  method?: 'GET' | 'POST' | 'DELETE'
  body?: unknown
  /** Login must not trigger the global sign-out on 401. */
  skipAuthHandling?: boolean
}

/** Sends a request and returns the JSON answer. */
export async function api<T>(path: string, options: Options = {}): Promise<T> {
  const res = await send(path, 'application/json', options)
  return (res.status === 204 ? undefined : await res.json()) as T
}

/**
 * Fetches a file. A plain link can't do this: the browser would not send the token with it.
 * fileName comes from the Content-Disposition header, null if the server gave none.
 */
export async function download(path: string): Promise<{ blob: Blob; fileName: string | null }> {
  const res = await send(path, '*/*')
  const fileName = /filename="([^"]+)"/.exec(res.headers.get('Content-Disposition') ?? '')?.[1] ?? null
  return { blob: await res.blob(), fileName }
}

const WAKE_RETRY_MS = 3000
const WAKE_GIVE_UP_MS = 5 * 60_000

/**
 * Pings the health endpoint so that a sleeping server starts now, not at the first click. Settles once the server
 * answers, the signal aborts, or five minutes have passed; it never throws, since signing in reports real failures.
 * "no-cors": the backend allows cross-origin calls only under /api, and that something answered is all we need to know.
 */
export async function wakeServer(signal: AbortSignal): Promise<void> {
  const giveUpAt = Date.now() + WAKE_GIVE_UP_MS
  while (!signal.aborted && Date.now() < giveUpAt) {
    try {
      await fetch(`${API_URL}/actuator/health`, { mode: 'no-cors', cache: 'no-store', signal })
      return
    } catch {
      await new Promise(resolve => setTimeout(resolve, WAKE_RETRY_MS))
    }
  }
}

/** What every request shares: the token, the body, and turning failures into an ApiError. */
async function send(path: string, accept: string, { method = 'GET', body, skipAuthHandling = false }: Options = {}): Promise<Response> {
  const headers: Record<string, string> = { Accept: accept }
  if (token) headers.Authorization = `Bearer ${token}`
  // FormData (file uploads) sets its own multipart Content-Type with the boundary; everything else is JSON.
  const isForm = body instanceof FormData
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'
  const payload = body === undefined ? undefined : isForm ? body : JSON.stringify(body)

  let res: Response
  try {
    res = await fetch(API_URL + path, { method, headers, body: payload })
  } catch {
    throw new ApiError(0, 'Cannot reach the ReuniteNet server. Is the backend running?')
  }

  if (res.status === 401 && !skipAuthHandling) onUnauthorized()
  if (!res.ok) {
    const problem = await res.json().catch(() => null) as { detail?: string; title?: string } | null
    throw new ApiError(res.status, problem?.detail ?? problem?.title ?? `Request failed (${res.status})`)
  }
  return res
}
