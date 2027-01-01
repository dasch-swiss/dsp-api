import { HttpErrorResponse } from '@angular/common/http';
import { ApiResponseError } from '@dasch-swiss/dsp-js';
import { AjaxError } from 'rxjs/ajax';

const WRITE_OUTCOME_UNKNOWN = 'write_outcome_unknown';

export function isWriteOutcomeUnknown(error: unknown): boolean {
  if (error instanceof ApiResponseError) {
    return isWriteOutcomeUnknown(error.error);
  }
  if (error instanceof HttpErrorResponse) {
    return hasOutcomeUnknownCode(error.status, error.error);
  }
  return error instanceof AjaxError && hasOutcomeUnknownCode(error.status, error.response);
}

function hasOutcomeUnknownCode(status: number, body: { errors?: unknown } | null | undefined): boolean {
  const errors = body?.errors;
  return (
    (status === 503 || status === 504) && Array.isArray(errors) && errors.some(e => e?.code === WRITE_OUTCOME_UNKNOWN)
  );
}
