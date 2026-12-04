import { Observable } from 'rxjs';
import * as rxjsAjax from 'rxjs/ajax';
import { AjaxRequest, AjaxResponse } from 'rxjs/ajax';
import { TestScheduler } from 'rxjs/testing';
import { setupAjaxMock, AjaxMock } from '../../test/ajax-mock-helper';
import { KnoraApiConfig, KnoraApiConfigOptions } from '../knora-api-config';
import { Endpoint } from './endpoint';

describe('Test class Endpoint', () => {
  let ajaxMock: AjaxMock;

  beforeEach(() => {
    ajaxMock = setupAjaxMock();
  });

  afterEach(() => {
    ajaxMock.cleanup();
  });

  it('should perform a GET request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpGet']().subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('GET');

      done();
    });
  });

  it('should perform an unsuccessful GET request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockError({ msg: 'Not Found' }, 404);

    endpoint['httpGet']().subscribe(
      _response => {},
      err => {
        expect(err.status).toEqual(404);

        const request = ajaxMock.getLastRequest();
        expect(request?.url).toBe('http://localhost:3333/test');
        expect(request?.method).toEqual('GET');

        done();
      }
    );
  });

  it('should perform a GET request providing a path segment', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpGet']('/mypath').subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test/mypath');
      expect(request?.method).toEqual('GET');

      done();
    });
  });

  it('should perform a GET request with authentication', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    endpoint.jsonWebToken = 'testtoken';

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpGet']().subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('GET');
      expect(request?.headers?.['Authorization']).toEqual('Bearer testtoken');

      done();
    });
  });

  it('should perform a GET request with optional header options', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpGet'](undefined, { 'my-feature-toggle': 'my-awesome-feature' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('GET');
      expect(request?.headers?.['my-feature-toggle']).toEqual('my-awesome-feature');

      done();
    });
  });

  it('should perform a POST request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPost']('', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('POST');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform an unsuccessful POST request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockError({ msg: 'Not Found' }, 404);

    endpoint['httpPost']('', { mydata: 'data' }).subscribe(
      _response => {},
      err => {
        expect(err.status).toEqual(404);

        const request = ajaxMock.getLastRequest();
        expect(request?.url).toBe('http://localhost:3333/test');
        expect(request?.method).toEqual('POST');
        expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
        expect(request?.body).toEqual({ mydata: 'data' });

        done();
      }
    );
  });

  it('should perform a POST request providing a path segment', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPost']('/mypath', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test/mypath');
      expect(request?.method).toEqual('POST');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a POST request with authentication', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    endpoint.jsonWebToken = 'testtoken';

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPost']('', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('POST');
      expect(request?.headers?.['Authorization']).toEqual('Bearer testtoken');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a POST request with default JSON content-type and optional header options', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPost'](undefined, { mydata: 'data' }, undefined, {
      'my-feature-toggle': 'my-awesome-feature',
    }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('POST');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.headers?.['my-feature-toggle']).toEqual('my-awesome-feature');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a POST request with SPARQL content-type and additional header options', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    const gravsearchQuery = `
                PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
                CONSTRUCT {

                    ?mainRes knora-api:isMainResource true .

                } WHERE {

                    ?mainRes a knora-api:Resource .

                    ?mainRes a <http://0.0.0.0:3333/ontology/0001/anything/v2#Thing> .
                }

                OFFSET 0
            `;

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPost'](undefined, gravsearchQuery, 'sparql', { 'my-feature-toggle': 'my-awesome-feature' }).subscribe(
      response => {
        expect(response.status).toEqual(200);
        expect(response.response).toEqual({ test: 'test' });

        const request = ajaxMock.getLastRequest();
        expect(request?.url).toBe('http://localhost:3333/test');
        expect(request?.method).toEqual('POST');
        expect(request?.headers?.['Content-Type']).toEqual('application/sparql-query; charset=utf-8');
        expect(request?.headers?.['my-feature-toggle']).toEqual('my-awesome-feature');
        expect(request?.body).toEqual(gravsearchQuery);

        done();
      }
    );
  });

  it('should perform a PUT request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPut']('', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('PUT');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform an an unsuccessful PUT request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockError({ msg: 'Not Found' }, 404);

    endpoint['httpPut']('', { mydata: 'data' }).subscribe(
      _response => {},
      err => {
        expect(err.status).toEqual(404);

        const request = ajaxMock.getLastRequest();
        expect(request?.url).toBe('http://localhost:3333/test');
        expect(request?.method).toEqual('PUT');
        expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
        expect(request?.body).toEqual({ mydata: 'data' });

        done();
      }
    );
  });

  it('should perform a PUT request providing a path segment', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPut']('/mypath', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test/mypath');
      expect(request?.method).toEqual('PUT');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a PUT request with authentication', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    endpoint.jsonWebToken = 'testtoken';

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPut']('/mypath', { mydata: 'data' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test/mypath');
      expect(request?.method).toEqual('PUT');
      expect(request?.headers?.['Authorization']).toEqual('Bearer testtoken');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a PUT request with default content-type and additional header options', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpPut'](undefined, { mydata: 'data' }, undefined, {
      'my-feature-toggle': 'my-awesome-feature',
    }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('PUT');
      expect(request?.headers?.['Content-Type']).toEqual('application/json; charset=utf-8');
      expect(request?.headers?.['my-feature-toggle']).toEqual('my-awesome-feature');
      expect(request?.body).toEqual({ mydata: 'data' });

      done();
    });
  });

  it('should perform a DELETE request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpDelete']().subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('DELETE');

      done();
    });
  });

  it('should perform an unsuccessful DELETE request', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockError({ msg: 'Not Found' }, 404);

    endpoint['httpDelete']().subscribe(
      _response => {},
      err => {
        expect(err.status).toEqual(404);

        const request = ajaxMock.getLastRequest();
        expect(request?.url).toBe('http://localhost:3333/test');
        expect(request?.method).toEqual('DELETE');

        done();
      }
    );
  });

  it('should perform a DELETE request providing a path segment', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpDelete']('/mypath').subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test/mypath');
      expect(request?.method).toEqual('DELETE');

      done();
    });
  });

  it('should perform a DELETE request with authentication', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    endpoint.jsonWebToken = 'testtoken';

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpDelete']().subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('DELETE');
      expect(request?.headers?.['Authorization']).toEqual('Bearer testtoken');

      done();
    });
  });

  it('should perform a DELETE request with additional header options', done => {
    const config = new KnoraApiConfig('http', 'localhost', 3333);

    const endpoint = new Endpoint(config, '/test');

    ajaxMock.setMockResponse({ test: 'test' });

    endpoint['httpDelete'](undefined, { 'my-feature-toggle': 'my-awesome-feature' }).subscribe(response => {
      expect(response.status).toEqual(200);
      expect(response.response).toEqual({ test: 'test' });

      const request = ajaxMock.getLastRequest();
      expect(request?.url).toBe('http://localhost:3333/test');
      expect(request?.method).toEqual('DELETE');
      expect(request?.headers?.['my-feature-toggle']).toEqual('my-awesome-feature');

      done();
    });
  });
});

describe('Endpoint retry policy', () => {
  let scheduler: TestScheduler;
  let ajaxSpy: jest.SpyInstance;
  let requests: AjaxRequest[];

  const failure = (status: number, headers: Record<string, string> = {}) => ({
    status,
    xhr: { getResponseHeader: (name: string) => headers[name] ?? null },
  });

  // Each call to ajax records its request and returns the next response; the last one repeats.
  const respondWith = (...responses: Observable<unknown>[]) => {
    ajaxSpy.mockImplementation((request: AjaxRequest) => {
      requests.push(request);
      return responses[Math.min(requests.length, responses.length) - 1];
    });
  };

  const callbacks = () => ({ onRetryStart: jest.fn(), onRetryEnd: jest.fn(), onRetryExhausted: jest.fn() });

  const endpointWith = (options: KnoraApiConfigOptions, token = '') =>
    new Endpoint(new KnoraApiConfig('http', 'localhost', 3333, '', token, false, options), '/test');

  beforeEach(() => {
    scheduler = new TestScheduler((actual, expected) => expect(actual).toEqual(expected));
    ajaxSpy = jest.spyOn(rxjsAjax, 'ajax');
    requests = [];
    jest.spyOn(Math, 'random').mockReturnValue(0); // no jitter
  });

  afterEach(() => jest.restoreAllMocks());

  it('retries a GET 503 with Retry-After after that delay', () => {
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': '3' })), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('3000ms a|');
    });
    expect(requests).toHaveLength(2);
  });

  it('lengthens the delay by the jitter', () => {
    jest.spyOn(Math, 'random').mockReturnValue(0.5);
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': '3' })), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('3450ms a|');
    });
  });

  it('reads Retry-After as an HTTP date', () => {
    scheduler.run(({ cold, expectObservable }) => {
      // Virtual time starts at the epoch.
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': new Date(4000).toUTCString() })), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('4000ms a|');
    });
  });

  it('does not retry when Retry-After reaches past the 60 s window', () => {
    const error = failure(503, { 'Retry-After': '3600' });
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('#', undefined, error);
    });
    expect(requests).toHaveLength(1);
  });

  it('ends the 503 window at 60 s', () => {
    const error = failure(503, { 'Retry-After': '5' });
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('60000ms #', undefined, error);
    });
    expect(requests).toHaveLength(13);
  });

  it('starts the window when the request is subscribed, not when it is created', () => {
    const error = failure(503, { 'Retry-After': '5' });
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error));
      const result$ = endpointWith({ retryPolicy: true })['httpGet']();
      expectObservable(result$, '30000ms ^').toBe('90000ms #', undefined, error);
    });
    expect(requests).toHaveLength(13);
  });

  it('does not retry a GET 503 without Retry-After', () => {
    const error = failure(503);
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('#', undefined, error);
    });
    expect(requests).toHaveLength(1);
  });

  it('does not retry a POST 503 without DSP-Not-Processed', () => {
    const error = failure(503, { 'Retry-After': '5' });
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpPost']('', {})).toBe('#', undefined, error);
    });
    expect(requests).toHaveLength(1);
  });

  it('retries a POST 503 with DSP-Not-Processed', () => {
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': '5', 'DSP-Not-Processed': 'true' })), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpPost']('', {})).toBe('5000ms a|');
    });
    expect(requests.map(r => r.method)).toEqual(['POST', 'POST']);
  });

  it('does not retry a POST with status 0', () => {
    const error = failure(0);
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpPost']('', {})).toBe('#', undefined, error);
    });
    expect(requests).toHaveLength(1);
  });

  it('does not retry a GET with status 0', () => {
    const error = { status: 0 }; // no xhr, so no headers
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error), cold('a|'));
      expectObservable(endpointWith({ retryPolicy: true })['httpGet']()).toBe('#', undefined, error);
    });
    expect(requests).toHaveLength(1);
  });

  it('sends a retried request with the token current at retry time', () => {
    const endpoint = endpointWith({ retryPolicy: true }, 'old-token');
    scheduler.run(({ cold, expectObservable }) => {
      const retryLater = cold('#', undefined, failure(503, { 'Retry-After': '1' }));
      ajaxSpy.mockImplementation((request: AjaxRequest) => {
        requests.push(request);
        if (requests.length === 1) {
          endpoint.jsonWebToken = 'new-token';
          return retryLater;
        }
        return cold('a|');
      });
      expectObservable(endpoint['httpGet']()).toBe('1000ms a|');
    });
    expect(requests.map(r => r.headers?.['Authorization'])).toEqual(['Bearer old-token', 'Bearer new-token']);
  });

  it('pairs onRetryStart with onRetryEnd when the retried request succeeds', () => {
    const options = { retryPolicy: true, ...callbacks() };
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': '1' })), cold('a|'));
      expectObservable(endpointWith(options)['httpGet']()).toBe('1000ms a|');
    });
    expect(options.onRetryStart).toHaveBeenCalledTimes(1);
    expect(options.onRetryEnd).toHaveBeenCalledTimes(1);
    expect(options.onRetryExhausted).not.toHaveBeenCalled();
  });

  it('calls onRetryExhausted and onRetryEnd when the retried request gives up', () => {
    const options = { retryPolicy: true, ...callbacks() };
    const error = failure(503, { 'Retry-After': '5' });
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error));
      expectObservable(endpointWith(options)['httpGet']()).toBe('60000ms #', undefined, error);
    });
    expect(options.onRetryStart).toHaveBeenCalledTimes(1);
    expect(options.onRetryExhausted).toHaveBeenCalledWith(error);
    expect(options.onRetryEnd).toHaveBeenCalledTimes(1);
  });

  it('calls onRetryEnd when the retried request is unsubscribed', () => {
    const options = { retryPolicy: true, ...callbacks() };
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, failure(503, { 'Retry-After': '5' })));
      expectObservable(endpointWith(options)['httpGet'](), '^ 1000ms !').toBe('');
    });
    expect(requests).toHaveLength(1);
    expect(options.onRetryStart).toHaveBeenCalledTimes(1);
    expect(options.onRetryEnd).toHaveBeenCalledTimes(1);
    expect(options.onRetryExhausted).not.toHaveBeenCalled();
  });

  it('calls no callback when the request is not retried', () => {
    const options = { retryPolicy: true, ...callbacks() };
    const error = failure(500);
    scheduler.run(({ cold, expectObservable }) => {
      respondWith(cold('#', undefined, error));
      expectObservable(endpointWith(options)['httpGet']()).toBe('#', undefined, error);
    });
    expect(options.onRetryStart).not.toHaveBeenCalled();
    expect(options.onRetryEnd).not.toHaveBeenCalled();
    expect(options.onRetryExhausted).not.toHaveBeenCalled();
  });

  describe('with the option off', () => {
    it('does not retry a POST that fails with 500', () => {
      const error = failure(500);
      scheduler.run(({ cold, expectObservable }) => {
        respondWith(cold('#', undefined, error), cold('a|'));
        expectObservable(endpointWith({})['httpPost']('', {})).toBe('#', undefined, error);
      });
      expect(requests).toHaveLength(1);
    });

    it('does not retry a GET 503 with Retry-After', () => {
      const error = failure(503, { 'Retry-After': '1' });
      scheduler.run(({ cold, expectObservable }) => {
        respondWith(cold('#', undefined, error), cold('a|'));
        expectObservable(endpointWith({})['httpGet']()).toBe('#', undefined, error);
      });
      expect(requests).toHaveLength(1);
    });

    it('builds the request once, when the method is called', () => {
      const endpoint = endpointWith({}, 'old-token');
      scheduler.run(({ cold, expectObservable }) => {
        respondWith(cold('a|'));
        const result$ = endpoint['httpGet']();
        endpoint.jsonWebToken = 'new-token';
        expectObservable(result$).toBe('a|');
      });
      expect(requests.map(r => r.headers?.['Authorization'])).toEqual(['Bearer old-token']);
    });
  });
});
