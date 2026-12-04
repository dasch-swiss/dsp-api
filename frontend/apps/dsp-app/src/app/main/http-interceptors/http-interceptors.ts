import { HttpInterceptorFn } from '@angular/common/http';
import { authInterceptorFn } from './auth.interceptor.fn';
import { iiifWithCredentialsInterceptorFn } from './iiif-with-credentials.interceptor.fn';
import { updateRetryInterceptorFn } from './update-retry.interceptor.fn';

/**
 * The app's HTTP interceptors, outermost first. The retry interceptor must stay first, so that every resend runs the
 * auth interceptor again and carries the current token.
 */
export const httpInterceptors: HttpInterceptorFn[] = [
  updateRetryInterceptorFn,
  authInterceptorFn,
  iiifWithCredentialsInterceptorFn,
];
