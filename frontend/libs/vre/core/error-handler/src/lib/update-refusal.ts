import { HttpErrorResponse } from '@angular/common/http';
import { ApiResponseError } from '@dasch-swiss/dsp-js';
import { AjaxError } from 'rxjs/ajax';
import { isWriteOutcomeUnknown } from './write-outcome';

/**
 * Whether a failed request was refused because DSP was being updated: a 503 that carries `Retry-After`. DSP-API's
 * other 503s, such as a search timeout, never carry it, except those that `isWriteOutcomeUnknown` recognises.
 * Accepts the error in any shape the app sees it.
 *
 * `decideRetry` in dsp-js resends requests on the same contract, and only on it, so the "being updated" notice and
 * this message both follow a refusal and nothing else, never a missing response (status 0). Change both together.
 */
export function isUpdateRefusal(error: unknown): boolean {
  if (isWriteOutcomeUnknown(error)) {
    return false;
  }
  if (error instanceof ApiResponseError) {
    return isUpdateRefusal(error.error);
  }
  if (error instanceof HttpErrorResponse) {
    return error.status === 503 && error.headers.get('Retry-After') !== null;
  }
  if (error instanceof AjaxError) {
    return error.status === 503 && (error.xhr?.getResponseHeader?.('Retry-After') ?? null) !== null;
  }
  return false;
}
