import { inject, Injectable } from '@angular/core';
import { OIDCApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { map, Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class EduIdApiService {
  private readonly _oidcApiService = inject(OIDCApiService);

  loginUrl(binding: string): string {
    return `${this._oidcApiService.configuration.basePath}/oidc/login?binding=${encodeURIComponent(binding)}`;
  }

  exchangeCode(code: string, verifier: string): Observable<string> {
    return this._oidcApiService.postOidcToken({ code, verifier }).pipe(map(response => response.token));
  }
}
