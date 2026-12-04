import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { decideRetry } from '@dasch-swiss/dsp-js';
import { AppConfigService } from '@dasch-swiss/vre/core/config';
import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { asyncScheduler, defer, finalize, retry, throwError, timer } from 'rxjs';

/**
 * Resends a request to DSP-API or ingest that was refused while DSP-API was being updated, as `decideRetry` allows,
 * and reports the resends to {@link UpdateRetryStatusService}.
 *
 * Must be the first interceptor: each attempt calls `next` again, so the interceptors after it, the auth
 * interceptor among them, run per attempt and the resent request carries the current token.
 */
export const updateRetryInterceptorFn: HttpInterceptorFn = (req, next) => {
  const appConfigService = inject(AppConfigService);
  const retryStatus = inject(UpdateRetryStatusService);

  // An empty base URL (an unset ingest URL) would match every request.
  const retriedUrls = [appConfigService.dspApiConfig.apiUrl, appConfigService.dspIngestConfig.url].filter(Boolean);
  if (!retriedUrls.some(url => req.url.startsWith(url))) {
    return next(req);
  }

  // The outer defer gives each subscription its own window; the inner one calls `next` again per attempt.
  return defer(() => {
    const start = asyncScheduler.now();
    let retrying = false;
    return defer(() => next(req)).pipe(
      retry({
        delay: (error: unknown) => {
          if (!(error instanceof HttpErrorResponse)) {
            return throwError(() => error);
          }
          const now = asyncScheduler.now();
          const decision = decideRetry({
            method: req.method,
            status: error.status,
            getHeader: name => error.headers.get(name),
            elapsedMs: now - start,
            nowMs: now,
          });
          if (!decision.retry) {
            return throwError(() => error);
          }
          if (!retrying) {
            retrying = true;
            retryStatus.retryStarted();
          }
          return timer(decision.delayMs);
        },
      }),
      finalize(() => {
        if (retrying) retryStatus.retryEnded();
      })
    );
  });
};
