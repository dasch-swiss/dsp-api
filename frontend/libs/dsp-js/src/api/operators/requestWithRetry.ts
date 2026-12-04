import { asyncScheduler, defer, finalize, Observable, retry, throwError, timer } from 'rxjs';
import { KnoraApiConfigOptions } from '../../knora-api-config';
import { decideRetry } from './retryPolicy';

/**
 * Sends a request and resends it as {@link decideRetry} allows.
 *
 * `request` is called again for every attempt, so each attempt builds its own headers. The retry window
 * starts when the result is subscribed. `onRetryStart` fires before the first resend; `onRetryEnd` fires once
 * after it, however the request ends (success, failure or unsubscribe).
 *
 * @category Internal
 */
export function requestWithRetry<T>(
  method: string,
  request: () => Observable<T>,
  options: KnoraApiConfigOptions
): Observable<T> {
  return defer(() => {
    const start = asyncScheduler.now();
    let retrying = false;
    return defer(request).pipe(
      retry({
        delay: error => {
          const now = asyncScheduler.now();
          const decision = decideRetry({
            method,
            status: error?.status,
            getHeader: name => error?.xhr?.getResponseHeader?.(name) ?? null,
            elapsedMs: now - start,
            nowMs: now,
          });
          if (!decision.retry) {
            if (retrying) options.onRetryExhausted?.(error);
            return throwError(() => error);
          }
          if (!retrying) {
            retrying = true;
            options.onRetryStart?.();
          }
          return timer(decision.delayMs);
        },
      }),
      finalize(() => {
        if (retrying) options.onRetryEnd?.();
      })
    );
  });
}
