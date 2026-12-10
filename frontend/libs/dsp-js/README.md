# @dasch-swiss/dsp-js

TypeScript client library for DSP-API (Digital Scholarly Publishing API).

## Overview

This library provides a JavaScript/TypeScript interface for interacting with DSP-API. It is built with DSP-APP in the [dsp-api repository](https://github.com/dasch-swiss/dsp-api/tree/main/frontend/libs/dsp-js) and is also published to npm for external consumers.

## Usage

Within `frontend/`, import via the path alias:

```typescript
import { KnoraApiConnection, KnoraApiConfig } from '@dasch-swiss/dsp-js';

const config = new KnoraApiConfig('https', 'api.example.com', 443);
const connection = new KnoraApiConnection(config);

// Authentication
connection.v2.auth.login('username', identifier, 'password').subscribe(response => {
  console.log('Logged in:', response);
});

// Fetch resources
connection.v2.res.getResource(resourceIri).subscribe(resource => {
  console.log('Resource:', resource);
});
```

## Retrying requests refused during a deploy

While DSP-API restarts, it refuses requests with `503 Service Unavailable` and a `Retry-After` header. A
refused request that DSP-API did no work for also carries `DSP-Not-Processed: true`. dsp-js can resend such
requests for you. This is off by default; turn it on with the seventh constructor parameter of
`KnoraApiConfig`:

```typescript
const config = new KnoraApiConfig('https', 'api.example.com', 443, '', '', false, {
  retryPolicy: true,
  onRetryStart: () => showBanner(),
  onRetryEnd: () => hideBanner(),
  onRetryExhausted: error => console.warn('DSP-API is still unavailable', error),
});
```

With `retryPolicy` on:

- `GET`, `HEAD` and `OPTIONS` requests are resent on a `503` that carries `Retry-After`, for up to 60 s.
- Any other request is resent only when that `503` also carries `DSP-Not-Processed: true`, so a write is never
  applied twice.
- A request that gets no response (status 0) is not resent: the browser reports the same for an offline user and
  for a response without CORS headers.
- Each resend waits for `Retry-After` (seconds or an HTTP date) raised to at least 1 s, plus 0 to 30 %, and
  rebuilds the request, so it carries the token current at that time. A `Retry-After` that reaches past the 60 s
  is not waited out: the request fails at once.
- The callbacks must not throw: an exception thrown in one replaces the error the subscriber receives.
- `onRetryStart` fires before the first resend of a request, and `onRetryEnd` once when that request ends:
  success, failure or unsubscribe. `onRetryExhausted` fires when a resent request fails for good.

The same rules are exported as `decideRetry`, for clients that send requests without dsp-js.

## NPM Package

This library is published to NPM as `@dasch-swiss/dsp-js` for external consumers.

## API Documentation

See the [DSP-API documentation](https://docs.dasch.swiss/) for full API reference.

## License

AGPL-3.0
