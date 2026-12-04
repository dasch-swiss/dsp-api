/**
 * What a failed request looks like to {@link decideRetry}.
 *
 * @category Config
 */
export interface RetryPolicyInput {
  /** The request's HTTP method, e.g. `GET` or `POST`. */
  method: string;
  /** The response status; 0 when no response arrived (offline, network or CORS failure). */
  status: number;
  /** Reads a response header; returns `null` when the header is absent or there is no response. */
  getHeader: (name: string) => string | null;
  /** Milliseconds since the first attempt of this request started. */
  elapsedMs: number;
  /** Current time in epoch milliseconds, against which an HTTP-date `Retry-After` is resolved. */
  nowMs: number;
  /** Jitter source returning a number in [0, 1); defaults to `Math.random`. */
  random?: () => number;
}

/**
 * The decision of {@link decideRetry}: retry after `delayMs` milliseconds, or give up.
 *
 * @category Config
 */
export type RetryDecision = { retry: true; delayMs: number } | { retry: false };

const RETRY_WINDOW_MS = 60_000;

/** The shortest delay before jitter, so a `Retry-After: 0` or a past date cannot make clients resend in a tight loop. */
const MIN_DELAY_MS = 1_000;

/**
 * Each delay is lengthened by up to this fraction, so clients do not retry in lock-step. Only lengthened, never
 * shortened: RFC 9110 reads `Retry-After` as the shortest wait.
 */
const JITTER = 0.3;

const SAFE_METHODS = ['GET', 'HEAD', 'OPTIONS'];

/**
 * Decides whether a failed DSP-API request is retried, and after how long.
 *
 * Only a 503 that carries a parsable `Retry-After` (seconds or an HTTP date) is retried: that is how DSP-API refuses
 * requests while it is being updated. Reads (`GET`, `HEAD`, `OPTIONS`) are retried on it; any other method only when
 * it also carries `DSP-Not-Processed: true`, the server's statement that it did no work for the request, so
 * resending cannot apply a write twice. A request that got no response (status 0) is never retried: the browser
 * reports the same for an offline user and for a response without CORS headers.
 *
 * Retries continue for up to 60 s after the first attempt. The delay is `Retry-After` raised to at least 1 s, then
 * lengthened by 0 to 30 % jitter and cut at the end of the window. When `Retry-After` itself reaches past the end of
 * the window, the request is not retried, so it is never resent earlier than the server asked.
 *
 * `isUpdateRefusal` in DSP-APP's error handler reads the same "503 with `Retry-After`" contract; change both together.
 *
 * @category Config
 */
export function decideRetry(input: RetryPolicyInput): RetryDecision {
  const { status, getHeader } = input;
  if (status !== 503) {
    return { retry: false };
  }

  const retryAfterMs = parseRetryAfter(getHeader('Retry-After'), input.nowMs);
  if (retryAfterMs === undefined) {
    return { retry: false };
  }

  const isRead = SAFE_METHODS.includes(input.method.toUpperCase());
  const notProcessed = getHeader('DSP-Not-Processed')?.trim().toLowerCase() === 'true';
  return isRead || notProcessed ? delayWithinWindow(retryAfterMs, input) : { retry: false };
}

function delayWithinWindow(retryAfterMs: number, input: RetryPolicyInput): RetryDecision {
  const remainingMs = RETRY_WINDOW_MS - input.elapsedMs;
  const baseMs = Math.max(retryAfterMs, MIN_DELAY_MS);
  if (baseMs > remainingMs) {
    return { retry: false };
  }
  const random = input.random ?? Math.random;
  const jitteredMs = Math.round(baseMs * (1 + random() * JITTER));
  return { retry: true, delayMs: Math.min(jitteredMs, remainingMs) };
}

/** Parses `Retry-After` as delta-seconds or an HTTP date; `undefined` when absent or unparsable. */
function parseRetryAfter(value: string | null, nowMs: number): number | undefined {
  if (value === null) {
    return undefined;
  }
  const trimmed = value.trim();
  if (/^\d+$/.test(trimmed)) {
    return Number(trimmed) * 1000;
  }
  // Date.parse also accepts strings such as "1.5" or "-1" as dates; an HTTP date always ends in GMT.
  const date = trimmed.endsWith('GMT') ? Date.parse(trimmed) : NaN;
  return Number.isNaN(date) ? undefined : Math.max(0, date - nowMs);
}
