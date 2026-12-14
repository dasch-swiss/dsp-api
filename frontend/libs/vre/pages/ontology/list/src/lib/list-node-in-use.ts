import { HttpErrorResponse } from '@angular/common/http';

/**
 * Whether dsp-api refused to delete a list node because it is in use: a resource uses it or a node under it, or a
 * property takes its values from it. The API's message names the node by its IRI, so the caller says it with the
 * node's label instead.
 *
 * The API gives no error code for this, so the match is on the words "in use", which both of its refusals carry
 * (`ListsResponder.deleteListItemRequestADM`). Should that wording change, the refusal reaches the global error
 * handler with the API's text, as before.
 */
export function isListNodeInUseRefusal(error: unknown): boolean {
  if (!(error instanceof HttpErrorResponse) || error.status !== 400) return false;
  const body = typeof error.error === 'string' ? error.error : JSON.stringify(error.error ?? '');
  return body.includes('in use');
}
