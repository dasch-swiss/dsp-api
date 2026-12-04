import { Injectable, signal } from '@angular/core';

/**
 * Counts the requests that are being resent because DSP-API refused them while it was being updated, so the
 * app shows one notice while any of them runs.
 */
@Injectable({
  providedIn: 'root',
})
export class UpdateRetryStatusService {
  private readonly _activeRetries = signal(0);

  /** The number of requests waiting to be resent or being resent. */
  readonly activeRetries = this._activeRetries.asReadonly();

  /** Called when a request is resent for the first time; every call is paired with one {@link retryEnded}. */
  retryStarted(): void {
    this._activeRetries.update(count => count + 1);
  }

  /** Called once when a request that was resent ends, however it ends. */
  retryEnded(): void {
    this._activeRetries.update(count => Math.max(0, count - 1));
  }
}
