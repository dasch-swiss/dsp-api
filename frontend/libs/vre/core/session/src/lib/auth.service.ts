import { Inject, Injectable } from '@angular/core';
import { KnoraApiConnection } from '@dasch-swiss/dsp-js';
import { GrafanaFaroService } from '@dasch-swiss/vre/3rd-party-services/analytics';
import { EduIdApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { DspApiConnectionToken, RouteConstants } from '@dasch-swiss/vre/core/config';
import { LocalizationService } from '@dasch-swiss/vre/shared/app-helper-services';
import { defer, finalize, switchMap, tap, throwError } from 'rxjs';
import { AccessTokenService } from './access-token.service';
import { UserService } from './user.service';

const EDU_ID_RETURN_PATH_KEY = 'eduIdReturnPath';
const EDU_ID_VERIFIER_KEY = 'eduIdVerifier';

export class EduIdSignInNotStartedError extends Error {
  constructor() {
    super('The edu-ID sign-in was not started in this browser tab');
  }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  constructor(
    private readonly _userService: UserService,
    private readonly _accessTokenService: AccessTokenService,
    @Inject(DspApiConnectionToken)
    private readonly _dspApiConnection: KnoraApiConnection,
    private readonly _grafanaFaroService: GrafanaFaroService,
    private readonly _localizationsService: LocalizationService,
    private readonly _eduIdApiService: EduIdApiService
  ) {}

  /**
   * Complete authentication by loading user and setting language preferences.
   * Must not reload the page: auto-login calls this on every startup, so a reload here would loop.
   * Interactive login reloads in `login$` instead.
   * @param encodedJWT
   * @param identifierOrIri can be email, username, or user IRI
   * @param identifierType type of identifier: 'email', 'username', or 'iri'
   */
  afterSuccessfulLogin$(encodedJWT: string, identifierOrIri: string, identifierType: 'email' | 'username' | 'iri') {
    this._dspApiConnection.v2.jsonWebToken = encodedJWT;
    this._accessTokenService.storeToken(encodedJWT);

    return this._userService.loadUser(identifierOrIri, identifierType).pipe(
      tap(user => {
        const lang = LocalizationService.parseLanguage(user.lang);
        if (lang) {
          this._localizationsService.currentLanguage = lang;
        }
        this._grafanaFaroService.trackEvent('auth.login', {
          identifierType,
        });
        this._grafanaFaroService.setUser(user.id);
      })
    );
  }

  /**
   * Log in with credentials, then reload the page. The API silently omits resources, values and
   * properties the user may not see, and loaded data is not re-fetched on identity change, so a
   * reload is what makes the current view reflect the new permissions (DEV-7410).
   * Auto-login on startup calls `afterSuccessfulLogin$` directly, as reloading there would loop.
   */
  login$(identifierType: 'email' | 'username', identifier: string, password: string) {
    return this._dspApiConnection.v2.auth.login(identifierType, identifier, password).pipe(
      switchMap(response => this.afterSuccessfulLogin$(response.body.token, identifier, identifierType)),
      tap(() => this.reloadPage())
    );
  }

  async startEduIdSignIn(): Promise<void> {
    const onCallbackPage = window.location.pathname === `/${RouteConstants.authCallback}`;
    sessionStorage.setItem(
      EDU_ID_RETURN_PATH_KEY,
      onCallbackPage ? '/' : window.location.pathname + window.location.search
    );
    const verifier = AuthService._base64Url(crypto.getRandomValues(new Uint8Array(32)));
    const digest = await crypto.subtle.digest(
      'SHA-256',
      Uint8Array.from(verifier, c => c.charCodeAt(0))
    );
    sessionStorage.setItem(EDU_ID_VERIFIER_KEY, verifier);
    this.navigateTo(this._eduIdApiService.loginUrl(AuthService._base64Url(new Uint8Array(digest))));
  }

  completeEduIdSignIn$(code: string) {
    return defer(() => {
      const verifier = sessionStorage.getItem(EDU_ID_VERIFIER_KEY);
      sessionStorage.removeItem(EDU_ID_VERIFIER_KEY);
      return verifier
        ? this._eduIdApiService.exchangeCode(code, verifier)
        : throwError(() => new EduIdSignInNotStartedError());
    }).pipe(
      switchMap(token => {
        const userIri = this._accessTokenService.decodeAccessToken(token)?.sub;
        return userIri
          ? this.afterSuccessfulLogin$(token, userIri, 'iri')
          : throwError(() => new Error('The edu-ID sign-in returned a token without a subject'));
      }),
      tap(() => this.returnFromEduIdSignIn())
    );
  }

  forgetEduIdVerifier(): void {
    sessionStorage.removeItem(EDU_ID_VERIFIER_KEY);
  }

  private static _base64Url(bytes: Uint8Array): string {
    return btoa(Array.from(bytes, b => String.fromCharCode(b)).join(''))
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/, '');
  }

  returnFromEduIdSignIn(): void {
    const path = sessionStorage.getItem(EDU_ID_RETURN_PATH_KEY);
    sessionStorage.removeItem(EDU_ID_RETURN_PATH_KEY);
    this.reloadTo(path ? AuthService._sameOriginPath(path) : '/');
  }

  private static _sameOriginPath(path: string): string {
    try {
      const url = new URL(path, window.location.origin);
      return url.origin === window.location.origin ? url.pathname + url.search + url.hash : '/';
    } catch {
      return '/';
    }
  }

  /**
   * Cleanup authentication state with configurable options
   */
  afterLogout(): void {
    this._userService.logout();
    this._accessTokenService.removeToken();
    this._dspApiConnection.v2.jsonWebToken = '';
    this._grafanaFaroService.trackEvent('auth.logout');
    this._grafanaFaroService.removeUser();
  }

  /**
   * Logout user - performs API logout and full cleanup
   */
  logout() {
    this._dspApiConnection.v2.auth
      .logout()
      .pipe(
        finalize(() => {
          this.afterLogout();
          this.reloadPage();
        })
      )
      .subscribe();
  }

  /**
   * Reloads the page after login or logout. Extracted as a seam so tests can intercept it:
   * `window.location.reload()` cannot be mocked under jsdom >=26 (the `location`
   * object and its members are [LegacyUnforgeable]).
   */
  reloadPage(): void {
    window.location.reload();
  }

  reloadTo(path: string): void {
    window.location.assign(path);
  }

  navigateTo(url: string): void {
    window.location.assign(url);
  }
}
