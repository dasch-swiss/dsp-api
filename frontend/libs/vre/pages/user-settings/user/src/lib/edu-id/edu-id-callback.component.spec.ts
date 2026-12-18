import { HttpErrorResponse } from '@angular/common/http';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AuthService, EduIdSignInNotStartedError } from '@dasch-swiss/vre/core/session';
import { AppProgressIndicatorComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { EduIdCallbackComponent } from './edu-id-callback.component';

describe('EduIdCallbackComponent', () => {
  let fixture: ComponentFixture<EduIdCallbackComponent>;
  let authService: jest.Mocked<
    Pick<AuthService, 'completeEduIdSignIn$' | 'returnFromEduIdSignIn' | 'forgetEduIdVerifier'>
  >;

  const openAt = (url: string) => {
    history.replaceState(null, '', url);
    fixture = TestBed.createComponent(EduIdCallbackComponent);
    fixture.detectChanges();
  };

  const errorText = () =>
    (fixture.nativeElement as HTMLElement).querySelector('[data-cy="edu-id-callback-error"]')?.textContent?.trim();

  beforeEach(() => {
    authService = {
      completeEduIdSignIn$: jest.fn().mockReturnValue(of(undefined)),
      returnFromEduIdSignIn: jest.fn(),
      forgetEduIdVerifier: jest.fn(),
    };

    TestBed.configureTestingModule({
      imports: [EduIdCallbackComponent],
      providers: [provideTranslateService(), { provide: AuthService, useValue: authService }],
    })
      .overrideComponent(EduIdCallbackComponent, {
        remove: { imports: [AppProgressIndicatorComponent, CenteredLayoutComponent] },
        add: { schemas: [CUSTOM_ELEMENTS_SCHEMA] },
      })
      .compileComponents();

    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      pages: {
        userSettings: {
          eduId: {
            callback: {
              errors: {
                unmapped_user: 'No DSP user for {{publicId}}',
                idp_error: 'The IdP refused',
                exchange_failed: 'Exchange failed',
                server_error: 'Server error',
                unknown: 'Unknown failure',
              },
            },
          },
        },
      },
    });
    translate.use('en');
  });

  afterEach(() => {
    jest.clearAllMocks();
    history.replaceState(null, '', '/');
  });

  it('should complete the sign-in with the code from the fragment', () => {
    openAt('/auth/callback#code=one-time-code');

    expect(authService.completeEduIdSignIn$).toHaveBeenCalledWith('one-time-code');
    expect(authService.returnFromEduIdSignIn).not.toHaveBeenCalled();
    expect(authService.forgetEduIdVerifier).not.toHaveBeenCalled();
    expect(errorText()).toBeUndefined();
  });

  it('should show the edu-ID public_id when no DSP user is mapped to it, and call no API', () => {
    openAt('/auth/callback#error=unmapped_user&public_id=123456789');

    expect(errorText()).toBe('No DSP user for 123456789');
    expect(authService.completeEduIdSignIn$).not.toHaveBeenCalled();
    expect(authService.returnFromEduIdSignIn).not.toHaveBeenCalled();
  });

  it('should show the message for a known error code', () => {
    openAt('/auth/callback#error=idp_error');

    expect(errorText()).toBe('The IdP refused');
    expect(authService.completeEduIdSignIn$).not.toHaveBeenCalled();
  });

  it('should forget the verifier of this tab when the redirect carries an error', () => {
    openAt('/auth/callback#error=idp_error');

    expect(authService.forgetEduIdVerifier).toHaveBeenCalledTimes(1);
  });

  it('should ask to sign in again when this tab holds no verifier', () => {
    authService.completeEduIdSignIn$.mockReturnValue(throwError(() => new EduIdSignInNotStartedError()));

    openAt('/auth/callback#code=one-time-code');

    expect(errorText()).toBe('Exchange failed');
  });

  it('should show a generic message for an error code it does not know', () => {
    openAt('/auth/callback#error=something_else');

    expect(errorText()).toBe('Unknown failure');
  });

  it('should show a message when the code exchange fails', () => {
    authService.completeEduIdSignIn$.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 400 })));

    openAt('/auth/callback#code=expired-code');

    expect(errorText()).toBe('Exchange failed');
  });

  it('should show a server error when the sign-in fails for another reason', () => {
    authService.completeEduIdSignIn$.mockReturnValue(throwError(() => new Error('no subject')));

    openAt('/auth/callback#code=one-time-code');

    expect(errorText()).toBe('Server error');
  });

  it('should leave out a public_id that is not one dsp-api sends', () => {
    openAt('/auth/callback#error=unmapped_user&public_id=call%20us%20at%20000');

    expect(errorText()).toBe('No DSP user for');
  });

  it('should return to the stored page without a message when the URL has no fragment', () => {
    openAt('/auth/callback');

    expect(authService.returnFromEduIdSignIn).toHaveBeenCalledTimes(1);
    expect(authService.forgetEduIdVerifier).toHaveBeenCalledTimes(1);
    expect(authService.completeEduIdSignIn$).not.toHaveBeenCalled();
    expect(errorText()).toBeUndefined();
  });

  it.each(['#code=one-time-code', '#error=unmapped_user&public_id=123456789', ''])(
    'should leave no fragment in the URL after opening it with "%s"',
    fragment => {
      openAt(`/auth/callback?x=1${fragment}`);

      expect(window.location.hash).toBe('');
      expect(window.location.pathname + window.location.search).toBe('/auth/callback?x=1');
    }
  );

  const byRole = (role: string) => (fixture.nativeElement as HTMLElement).querySelector(`[role="${role}"]`);

  it('should announce the sign-in in progress as a status, not an alert', () => {
    openAt('/auth/callback#code=one-time-code');

    expect(byRole('status')).not.toBeNull();
    expect(byRole('alert')).toBeNull();
  });

  it('should announce a failure as an alert and empty the status', () => {
    openAt('/auth/callback#error=idp_error');

    expect(byRole('alert')?.textContent?.trim()).toBe('The IdP refused');
    expect(byRole('status')?.textContent?.trim()).toBe('');
  });

  it('should move focus to the heading when the sign-in failed', async () => {
    openAt('/auth/callback#error=idp_error');
    await fixture.whenStable();

    expect(document.activeElement).toBe((fixture.nativeElement as HTMLElement).querySelector('h1'));
  });
});
