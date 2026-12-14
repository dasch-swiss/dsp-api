import { HttpErrorResponse } from '@angular/common/http';
import { isListNodeInUseRefusal } from './list-node-in-use';

const NODE = 'http://rdfh.ch/lists/0810/pCY4BDJgSuuFcsGMWRe4HA';

describe('isListNodeInUseRefusal', () => {
  it('recognises the refusal of a node in use, as dsp-api words it', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { message: `Node ${NODE} cannot be deleted, because it is in use.` },
    });
    expect(isListNodeInUseRefusal(error)).toBe(true);
  });

  it('recognises the refusal of a node whose child is in use, in a bare string body', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: `Node ${NODE} cannot be deleted, because its child ${NODE}x is in use.`,
    });
    expect(isListNodeInUseRefusal(error)).toBe(true);
  });

  it('leaves another bad request to the global error handler', () => {
    const error = new HttpErrorResponse({ status: 400, error: { message: 'Root node comments cannot be deleted.' } });
    expect(isListNodeInUseRefusal(error)).toBe(false);
  });

  it('leaves other statuses and errors alone', () => {
    expect(isListNodeInUseRefusal(new HttpErrorResponse({ status: 403, error: 'in use' }))).toBe(false);
    expect(isListNodeInUseRefusal(new Error('in use'))).toBe(false);
  });
});
