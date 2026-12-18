import { inject, Injectable } from '@angular/core';
import { OIDCApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { map, Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class EduIdApiService {
  private readonly _oidcApiService = inject(OIDCApiService);

  loginUrl(): string {
    return `${this._oidcApiService.configuration.basePath}/oidc/login`;
  }

  exchangeCode(code: string): Observable<string> {
    return this._oidcApiService.postOidcToken({ code }).pipe(map(response => response.token));
  }
}
