import { HttpErrorResponse } from '@angular/common/http';
import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  Injector,
  OnInit,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService, EduIdSignInNotStartedError } from '@dasch-swiss/vre/core/session';
import { AppProgressIndicatorComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';

const KNOWN_ERRORS = [
  'idp_error',
  'invalid_state',
  'invalid_token',
  'unmapped_user',
  'inactive_user',
  'server_error',
  'exchange_failed',
] as const;

type EduIdSignInError = (typeof KNOWN_ERRORS)[number] | 'unknown';

interface ShownError {
  key: EduIdSignInError;
  publicId: string;
}

@Component({
  selector: 'app-edu-id-callback',
  template: `
    <app-centered-layout>
      <section class="edu-id-callback">
        <h1 #heading tabindex="-1">
          {{
            (error() ? 'pages.userSettings.eduId.callback.failedTitle' : 'pages.userSettings.eduId.callback.title')
              | translate
          }}
        </h1>
        @if (!error()) {
          <app-progress-indicator />
        }
        <p role="status">
          @if (!error()) {
            {{ 'pages.userSettings.eduId.callback.signingIn' | translate }}
          }
        </p>
        @if (error(); as shown) {
          <p role="alert" data-cy="edu-id-callback-error">
            {{ 'pages.userSettings.eduId.callback.errors.' + shown.key | translate: { publicId: shown.publicId } }}
          </p>
        }
      </section>
    </app-centered-layout>
  `,
  styles: [
    `
      .edu-id-callback {
        overflow-wrap: anywhere;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AppProgressIndicatorComponent, CenteredLayoutComponent, TranslatePipe],
})
export class EduIdCallbackComponent implements OnInit {
  private readonly _authService = inject(AuthService);
  private readonly _destroyRef = inject(DestroyRef);
  private readonly _injector = inject(Injector);
  private readonly _heading = viewChild.required<ElementRef<HTMLElement>>('heading');

  readonly error = signal<ShownError | null>(null);

  ngOnInit() {
    const fragment = new URLSearchParams(window.location.hash.slice(1));
    history.replaceState(history.state, '', window.location.pathname + window.location.search);

    const code = fragment.get('code');
    const error = fragment.get('error');
    if (code) {
      this._authService
        .completeEduIdSignIn$(code)
        .pipe(takeUntilDestroyed(this._destroyRef))
        .subscribe({
          error: (e: unknown) =>
            this._showError(
              (e instanceof HttpErrorResponse && e.status === 400) || e instanceof EduIdSignInNotStartedError
                ? 'exchange_failed'
                : 'server_error',
              ''
            ),
        });
    } else if (error) {
      this._authService.forgetEduIdVerifier();
      const publicId = fragment.get('public_id') ?? '';
      this._showError(error, /^[A-Za-z0-9]{1,64}$/.test(publicId) ? publicId : '');
    } else {
      this._authService.forgetEduIdVerifier();
      this._authService.returnFromEduIdSignIn();
    }
  }

  private _showError(code: string, publicId: string) {
    const key = KNOWN_ERRORS.find(known => known === code) ?? 'unknown';
    this.error.set({ key, publicId });
    afterNextRender(() => this._heading().nativeElement.focus(), { injector: this._injector });
  }
}
