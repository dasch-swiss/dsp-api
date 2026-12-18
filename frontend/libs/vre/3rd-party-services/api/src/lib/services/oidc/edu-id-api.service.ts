import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { OIDCApiService, OidcClaimsResponse } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { catchError, map, Observable, of, throwError } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class EduIdApiService {
  private readonly _oidcApiService = inject(OIDCApiService);

  loginUrl(): string {
    return `${this._oidcApiService.configuration.basePath}/oidc/login`;
  }

  exchangeCode(code: string): Observable<string> {
    return this._oidcApiService.postOidcToken({ code }).pipe(map(response => response.token));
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
