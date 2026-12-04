import { authInterceptorFn } from './auth.interceptor.fn';
import { httpInterceptors } from './http-interceptors';
import { updateRetryInterceptorFn } from './update-retry.interceptor.fn';

describe('httpInterceptors', () => {
  it('runs the retry interceptor before the auth interceptor', () => {
    expect(httpInterceptors[0]).toBe(updateRetryInterceptorFn);
    expect(httpInterceptors.indexOf(authInterceptorFn)).toBeGreaterThan(0);
  });
});
