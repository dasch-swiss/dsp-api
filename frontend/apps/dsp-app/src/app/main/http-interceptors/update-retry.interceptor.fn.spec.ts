import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { fakeAsync, TestBed, tick } from '@angular/core/testing';
import { AppConfigService } from '@dasch-swiss/vre/core/config';
import { AccessTokenService } from '@dasch-swiss/vre/core/session';
import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { authInterceptorFn } from './auth.interceptor.fn';
import { updateRetryInterceptorFn } from './update-retry.interceptor.fn';

const API = 'http://api.test';
const UNAVAILABLE = { status: 503, statusText: 'Service Unavailable' };

describe('updateRetryInterceptorFn', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let retryStatus: UpdateRetryStatusService;
  let token: string;
  let ingestUrl: string;

  beforeEach(() => {
    // No jitter: every delay is exactly the policy's base delay.
    jest.spyOn(Math, 'random').mockReturnValue(0);
    token = 'first-token';
    ingestUrl = 'http://ingest.test';

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([updateRetryInterceptorFn, authInterceptorFn])),
        provideHttpClientTesting(),
        {
          provide: AppConfigService,
          useValue: {
            dspApiConfig: { apiUrl: API },
            dspIngestConfig: {
              get url() {
                return ingestUrl;
              },
            },
            dspIiifConfig: { iiifUrl: 'http://iiif.test' },
          },
        },
        { provide: AccessTokenService, useValue: { getAccessToken: () => token } },
      ],
    });

    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    retryStatus = TestBed.inject(UpdateRetryStatusService);
  });

  afterEach(() => {
    backend.verify();
    jest.restoreAllMocks();
  });

  it('resends a GET refused with Retry-After and delivers the later success', fakeAsync(() => {
    const next = jest.fn();
    http.get(`${API}/v2/resources`).subscribe(next);

    backend.expectOne(`${API}/v2/resources`).flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '3' } });
    expect(retryStatus.activeRetries()).toBe(1);

    tick(2999);
    backend.expectNone(`${API}/v2/resources`);
    tick(1);
    backend.expectOne(`${API}/v2/resources`).flush({ ok: true });

    expect(next).toHaveBeenCalledWith({ ok: true });
    expect(retryStatus.activeRetries()).toBe(0);
  }));

  it('fails a POST refused without DSP-Not-Processed at once and does not resend it', fakeAsync(() => {
    const error = jest.fn();
    http.post(`${API}/v2/values`, {}).subscribe({ error });

    backend.expectOne(`${API}/v2/values`).flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '5' } });
    tick(60_000);

    backend.expectNone(`${API}/v2/values`);
    expect(error).toHaveBeenCalledWith(expect.any(HttpErrorResponse));
    expect(retryStatus.activeRetries()).toBe(0);
  }));

  it('resends a POST refused with DSP-Not-Processed once and delivers the success', fakeAsync(() => {
    const next = jest.fn();
    http.post(`${API}/v2/values`, { value: 1 }).subscribe(next);

    backend
      .expectOne(`${API}/v2/values`)
      .flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '5', 'DSP-Not-Processed': 'true' } });
    tick(5000);
    const resent = backend.expectOne(`${API}/v2/values`);
    expect(resent.request.body).toEqual({ value: 1 });
    resent.flush({ ok: true });

    expect(next).toHaveBeenCalledWith({ ok: true });
    expect(retryStatus.activeRetries()).toBe(0);
  }));

  it('sends the token that is current when the request is resent', fakeAsync(() => {
    http.get(`${API}/v2/resources`).subscribe();

    const first = backend.expectOne(`${API}/v2/resources`);
    expect(first.request.headers.get('Authorization')).toBe('Bearer first-token');
    first.flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '1' } });

    token = 'renewed-token';
    tick(1000);

    const resent = backend.expectOne(`${API}/v2/resources`);
    expect(resent.request.headers.get('Authorization')).toBe('Bearer renewed-token');
    resent.flush({});
  }));

  it('does not resend a GET without a response, and does not count it', fakeAsync(() => {
    const error = jest.fn();
    http.get(`${API}/v2/resources`).subscribe({ error });

    backend.expectOne(`${API}/v2/resources`).error(new ProgressEvent('error'), { status: 0 });
    expect(retryStatus.activeRetries()).toBe(0);
    tick(10_000);

    backend.expectNone(`${API}/v2/resources`);
    expect(error).toHaveBeenCalledTimes(1);
  }));

  it('waits Retry-After plus the jitter, never less', fakeAsync(() => {
    jest.spyOn(Math, 'random').mockReturnValue(0.5);
    http.get(`${API}/v2/resources`).subscribe();

    backend.expectOne(`${API}/v2/resources`).flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '2' } });
    tick(2299);
    backend.expectNone(`${API}/v2/resources`);
    tick(1);
    backend.expectOne(`${API}/v2/resources`).flush({});
  }));

  it('does not resend a POST without a response', fakeAsync(() => {
    const error = jest.fn();
    http.post(`${API}/v2/values`, {}).subscribe({ error });

    backend.expectOne(`${API}/v2/values`).error(new ProgressEvent('error'), { status: 0 });
    tick(10_000);

    backend.expectNone(`${API}/v2/values`);
    expect(error).toHaveBeenCalledTimes(1);
  }));

  it('releases the count when the request is cancelled while it waits to be resent', fakeAsync(() => {
    const subscription = http.get(`${API}/v2/resources`).subscribe();
    backend.expectOne(`${API}/v2/resources`).flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '5' } });
    expect(retryStatus.activeRetries()).toBe(1);

    subscription.unsubscribe();

    expect(retryStatus.activeRetries()).toBe(0);
    tick(5000);
    backend.expectNone(`${API}/v2/resources`);
  }));

  it('leaves requests to other hosts alone when the ingest URL is not set', fakeAsync(() => {
    ingestUrl = '';
    const error = jest.fn();
    http.get('http://elsewhere.test/data').subscribe({ error });

    backend.expectOne('http://elsewhere.test/data').flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '1' } });
    tick(60_000);

    backend.expectNone('http://elsewhere.test/data');
    expect(error).toHaveBeenCalledTimes(1);
  }));

  it('leaves requests to other hosts alone', fakeAsync(() => {
    const error = jest.fn();
    http.get('http://elsewhere.test/data').subscribe({ error });

    backend.expectOne('http://elsewhere.test/data').flush(null, { ...UNAVAILABLE, headers: { 'Retry-After': '1' } });
    tick(60_000);

    backend.expectNone('http://elsewhere.test/data');
    expect(error).toHaveBeenCalledTimes(1);
  }));
});
