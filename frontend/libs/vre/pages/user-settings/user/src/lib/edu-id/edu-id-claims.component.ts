import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EduIdApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, map, of } from 'rxjs';

interface Claim {
  name: string;
  value: string;
  structured: boolean;
}

interface ClaimSection {
  id: string;
  titleKey: string;
  claims: Claim[] | null;
}

type ClaimsState =
  | { kind: 'loading' }
  | { kind: 'empty' }
  | { kind: 'failed' }
  | { kind: 'loaded'; receivedAt: string; sections: ClaimSection[] };

const claimsOf = (source: object | undefined): Claim[] | null =>
  source === undefined
    ? null
    : Object.entries(source).map(([name, value]) =>
        typeof value === 'string'
          ? { name, value, structured: false }
          : { name, value: JSON.stringify(value, null, 2), structured: typeof value === 'object' && value !== null }
      );

@Component({
  selector: 'app-edu-id-claims',
  template: `
    <section class="edu-id-claims">
      @let s = state();
      @if (s.kind === 'loaded') {
        <p>{{ 'pages.userSettings.eduId.claims.receivedAt' | translate: { date: s.receivedAt | date: 'medium' } }}</p>
        @for (section of s.sections; track section.id) {
          <h2 [id]="section.id">{{ section.titleKey | translate }}</h2>
          @if (section.claims; as claims) {
            <table data-cy="edu-id-claims-table" [attr.aria-labelledby]="section.id">
              <thead>
                <tr>
                  <th scope="col">{{ 'pages.userSettings.eduId.claims.claim' | translate }}</th>
                  <th scope="col">{{ 'pages.userSettings.eduId.claims.value' | translate }}</th>
                </tr>
              </thead>
              <tbody>
                @for (claim of claims; track claim.name) {
                  <tr>
                    <th scope="row">{{ claim.name }}</th>
                    <td>
                      @if (claim.structured) {
                        <pre>{{ claim.value }}</pre>
                      } @else {
                        {{ claim.value }}
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          } @else {
            <p data-cy="edu-id-claims-not-jwt">{{ 'pages.userSettings.eduId.claims.notJwt' | translate }}</p>
          }
        }
      }
      <p role="status">
        @switch (s.kind) {
          @case ('loading') {
            {{ 'pages.userSettings.eduId.claims.loading' | translate }}
          }
          @case ('empty') {
            <span data-cy="edu-id-claims-empty">{{ 'pages.userSettings.eduId.claims.empty' | translate }}</span>
          }
          @case ('failed') {
            {{ 'pages.userSettings.eduId.claims.failed' | translate }}
          }
        }
      </p>
    </section>
  `,
  styles: [
    `
      .edu-id-claims {
        overflow-wrap: anywhere;
      }
      table {
        width: 100%;
        border-collapse: collapse;
        margin-bottom: 24px;
      }
      th,
      td {
        text-align: left;
        vertical-align: top;
        padding: 8px;
        border-bottom: 1px solid #e0e0e0;
      }
      th[scope='row'] {
        font-weight: normal;
      }
      pre {
        margin: 0;
        white-space: pre-wrap;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, TranslatePipe],
})
export class EduIdClaimsComponent {
  private readonly _eduIdApiService = inject(EduIdApiService);

  readonly state = toSignal<ClaimsState, ClaimsState>(
    this._eduIdApiService.claims().pipe(
      map((claims): ClaimsState => {
        if (claims === null) {
          return { kind: 'empty' };
        }
        return {
          kind: 'loaded',
          receivedAt: claims.receivedAt,
          sections: [
            {
              id: 'edu-id-id-token',
              titleKey: 'pages.userSettings.eduId.claims.idToken',
              claims: claimsOf(claims.idToken),
            },
            {
              id: 'edu-id-access-token',
              titleKey: 'pages.userSettings.eduId.claims.accessToken',
              claims: claimsOf(claims.accessToken),
            },
            {
              id: 'edu-id-userinfo',
              titleKey: 'pages.userSettings.eduId.claims.userInfo',
              claims: claimsOf(claims.userInfo),
            },
          ],
        };
      }),
      catchError(() => of<ClaimsState>({ kind: 'failed' }))
    ),
    { initialValue: { kind: 'loading' } }
  );
}
