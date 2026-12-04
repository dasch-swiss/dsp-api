/**
 * Optional behaviour of a `KnoraApiConnection`. The callbacks must not throw: an exception thrown in one
 * replaces the error the request's subscriber receives.
 *
 * @category Config
 */
export interface KnoraApiConfigOptions {
  /**
   * Resend requests that DSP-API refused while it was briefly unavailable, such as during a deploy, as
   * `decideRetry` allows. Off by default: each request is sent once.
   */
  retryPolicy?: boolean;
  /** Called when a request is about to be resent for the first time. */
  onRetryStart?: () => void;
  /** Called once when a request that was resent ends: success, failure or unsubscribe. */
  onRetryEnd?: () => void;
  /**
   * Called when a request that was resent fails for good, with the error its subscriber then receives, usually an
   * `AjaxError`.
   */
  onRetryExhausted?: (error: unknown) => void;
}

/**
 * Configuration to instantiate a `KnoraApiConnection`.
 *
 * @category Config
 */
export class KnoraApiConfig {
  static readonly PROTOCOL_HTTP = 'http';
  static readonly PROTOCOL_HTTPS = 'https';

  static readonly DEFAULT_PORT_HTTP = 80;
  static readonly DEFAULT_PORT_HTTPS = 443;

  /**
   * The full API URL
   */
  get apiUrl(): string {
    return `${this.apiProtocol}://${this.apiHost}${this.apiPort !== null ? `:${this.apiPort}` : ''}${this.apiPath}`;
  }

  /**
   * @param apiProtocol the protocol of the API (http or https)
   * @param apiHost the DSP-API base URL
   * @param apiPort the port of DSP-API
   * @param apiPath the base path following host and port, if any.
   * @param jsonWebToken token to identify the user
   * @param logErrors determines whether errors should be logged to the console
   * @param options optional behaviour, see {@link KnoraApiConfigOptions}
   */
  constructor(
    public apiProtocol: 'http' | 'https',
    public apiHost: string,
    public apiPort: number | null = null,
    public apiPath = '',
    public jsonWebToken = '',
    public logErrors = false,
    public options: KnoraApiConfigOptions = {}
  ) {
    // Remove port in case it's the default one
    if (apiProtocol === KnoraApiConfig.PROTOCOL_HTTP && apiPort === KnoraApiConfig.DEFAULT_PORT_HTTP) {
      this.apiPort = null;
    } else if (apiProtocol === KnoraApiConfig.PROTOCOL_HTTPS && apiPort === KnoraApiConfig.DEFAULT_PORT_HTTPS) {
      this.apiPort = null;
    }
  }
}
