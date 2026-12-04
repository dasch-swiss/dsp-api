import { decideRetry, RetryPolicyInput } from './retryPolicy';

describe('decideRetry', () => {
  const input = (overrides: Partial<RetryPolicyInput>, headers: Record<string, string> = {}): RetryPolicyInput => ({
    method: 'GET',
    status: 503,
    getHeader: name => headers[name] ?? null,
    elapsedMs: 0,
    nowMs: 0,
    random: () => 0, // no jitter
    ...overrides,
  });

  it('retries a GET 503 with Retry-After in seconds after that many seconds', () => {
    expect(decideRetry(input({}, { 'Retry-After': '3' }))).toEqual({ retry: true, delayMs: 3000 });
  });

  it('lengthens the delay by at most 30 % and never shortens it', () => {
    expect(decideRetry(input({ random: () => 0 }, { 'Retry-After': '10' }))).toEqual({ retry: true, delayMs: 10000 });
    expect(decideRetry(input({ random: () => 0.5 }, { 'Retry-After': '10' }))).toEqual({ retry: true, delayMs: 11500 });
    expect(decideRetry(input({ random: () => 0.999999 }, { 'Retry-After': '10' }))).toEqual({
      retry: true,
      delayMs: 13000,
    });
  });

  it('reads Retry-After as an HTTP date', () => {
    const nowMs = Date.parse('Wed, 02 Dec 2026 10:00:00 GMT');
    expect(decideRetry(input({ nowMs }, { 'Retry-After': 'Wed, 02 Dec 2026 10:00:04 GMT' }))).toEqual({
      retry: true,
      delayMs: 4000,
    });
  });

  it('cuts the jitter at the end of the 60 s window, but never below Retry-After', () => {
    expect(decideRetry(input({ elapsedMs: 50_000, random: () => 0.999999 }, { 'Retry-After': '9' }))).toEqual({
      retry: true,
      delayMs: 10_000,
    });
  });

  it('does not retry when Retry-After reaches past the end of the window', () => {
    expect(decideRetry(input({ elapsedMs: 50_000 }, { 'Retry-After': '11' }))).toEqual({ retry: false });
    expect(decideRetry(input({}, { 'Retry-After': '3600' }))).toEqual({ retry: false });
  });

  it('gives up once the 60 s window has passed', () => {
    expect(decideRetry(input({ elapsedMs: 60_000 }, { 'Retry-After': '5' }))).toEqual({ retry: false });
  });

  it('does not retry a GET 503 without Retry-After, or with an unparsable one', () => {
    expect(decideRetry(input({}))).toEqual({ retry: false });
    expect(decideRetry(input({}, { 'Retry-After': 'soon' }))).toEqual({ retry: false });
    expect(decideRetry(input({}, { 'Retry-After': '1.5' }))).toEqual({ retry: false });
    expect(decideRetry(input({}, { 'Retry-After': '-1' }))).toEqual({ retry: false });
  });

  it('raises Retry-After: 0 or a past date to 1 s before jitter', () => {
    expect(decideRetry(input({}, { 'Retry-After': '0' }))).toEqual({ retry: true, delayMs: 1000 });
    expect(decideRetry(input({ random: () => 0.999999 }, { 'Retry-After': '0' }))).toEqual({
      retry: true,
      delayMs: 1300,
    });
    const nowMs = Date.parse('Wed, 02 Dec 2026 10:00:00 GMT');
    expect(decideRetry(input({ nowMs }, { 'Retry-After': 'Wed, 02 Dec 2026 09:00:00 GMT' }))).toEqual({
      retry: true,
      delayMs: 1000,
    });
  });

  it('does not retry other statuses', () => {
    expect(decideRetry(input({ status: 500 }, { 'Retry-After': '5' }))).toEqual({ retry: false });
    expect(decideRetry(input({ status: 502 }, { 'Retry-After': '5' }))).toEqual({ retry: false });
  });

  it('does not retry a request without a response (status 0), read or write', () => {
    expect(decideRetry(input({ status: 0 }))).toEqual({ retry: false });
    expect(decideRetry(input({ method: 'POST', status: 0 }))).toEqual({ retry: false });
  });

  it('does not retry a POST 503 without DSP-Not-Processed', () => {
    expect(decideRetry(input({ method: 'POST' }, { 'Retry-After': '5' }))).toEqual({ retry: false });
  });

  it('retries a write 503 with Retry-After and DSP-Not-Processed: true', () => {
    for (const method of ['POST', 'PUT', 'PATCH', 'DELETE']) {
      expect(decideRetry(input({ method }, { 'Retry-After': '5', 'DSP-Not-Processed': 'true' }))).toEqual({
        retry: true,
        delayMs: 5000,
      });
    }
  });

  it('does not retry a write 503 with DSP-Not-Processed but without Retry-After', () => {
    expect(decideRetry(input({ method: 'POST' }, { 'DSP-Not-Processed': 'true' }))).toEqual({ retry: false });
  });
});
