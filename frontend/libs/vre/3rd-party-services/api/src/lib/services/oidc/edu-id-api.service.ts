import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { OIDCApiService, OidcClaimsResponse } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { catchError, map, Observable, of, throwError } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class EduIdApiService {
  private readonly _oidcApiService = inject(OIDCApiService);

  loginUrl(binding: string): string {
    return `${this._oidcApiService.configuration.basePath}/oidc/login?binding=${encodeURIComponent(binding)}`;
  }

  exchangeCode(code: string, verifier: string): Observable<string> {
    return this._oidcApiService.postOidcToken({ code, verifier }).pipe(map(response => response.token));
  }

  claims(): Observable<OidcClaimsResponse | null> {
    return this._oidcApiService
      .getOidcClaims()
      .pipe(
        catchError((e: unknown) =>
          e instanceof HttpErrorResponse && e.status === 404 ? of(null) : throwError(() => e)
        )
      );
  }
}
