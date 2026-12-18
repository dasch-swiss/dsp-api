import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '@dasch-swiss/vre/core/session';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { NEVER, Observable, throwError } from 'rxjs';
import { expect, fn, waitFor, within } from 'storybook/test';
import { EduIdCallbackComponent } from './edu-id-callback.component';

const meta: Meta<EduIdCallbackComponent> = {
  title: 'Pages / User Settings / edu-ID Callback',
  component: EduIdCallbackComponent,
  argTypes: {},
};
export default meta;
type Story = StoryObj<EduIdCallbackComponent>;

const openWithFragment = (fragment: string) => () => {
  history.replaceState(null, '', `${window.location.pathname}${window.location.search}#${fragment}`);
};

const withCodeExchange = (completeEduIdSignIn$: () => Observable<void>) =>
  applicationConfig({
    providers: [
      {
        provide: AuthService,
        useValue: { completeEduIdSignIn$, returnFromEduIdSignIn: fn(), forgetEduIdVerifier: fn() },
      },
    ],
  });

export const AnnouncesTheSignInInProgress: Story = {
  name: 'Announces the sign-in in progress as a status while the code is exchanged',
  beforeEach: openWithFragment('code=one-time-code'),
  decorators: [withCodeExchange(() => NEVER)],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);
    await step('The heading names the sign-in', async () => {
      await expect(canvas.getByRole('heading', { level: 1 })).toHaveTextContent('Signing in with edu-ID');
    });
    await step('The progress is a status, and nothing is an alert', async () => {
      await waitFor(() => expect(canvas.getByRole('status')).toHaveTextContent('Signing in...'));
      await expect(canvas.queryByRole('alert')).toBeNull();
    });
  },
};

export const AlertsWhenTheCodeExchangeFails: Story = {
  name: 'Alerts that the sign-in link expired when the code exchange fails',
  beforeEach: openWithFragment('code=expired-code'),
  decorators: [withCodeExchange(() => throwError(() => new HttpErrorResponse({ status: 400 })))],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);
    await step('The failure is named in the heading', async () => {
      await waitFor(() =>
        expect(canvas.getByRole('heading', { level: 1 })).toHaveTextContent('Sign-in with edu-ID failed')
      );
    });
    await step('The message is an alert, and the progress status is empty', async () => {
      await expect(canvas.getByRole('alert')).toHaveTextContent('The sign-in link has expired or was already used.');
      await expect(canvas.getByRole('status').textContent?.trim()).toBe('');
    });
  },
};

export const ShowsThePublicIdWhenNoUserIsMapped: Story = {
  name: 'Shows the edu-ID public_id when no DSP user is mapped to it',
  beforeEach: () => {
    history.replaceState(
      null,
      '',
      `${window.location.pathname}${window.location.search}#error=unmapped_user&public_id=123456789`
    );
  },
  decorators: [
    applicationConfig({
      providers: [
        {
          provide: AuthService,
          useValue: { completeEduIdSignIn$: fn(), returnFromEduIdSignIn: fn(), forgetEduIdVerifier: fn() },
        },
      ],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);
    await step('The failure is named in the heading', async () => {
      await expect(canvas.getByRole('heading', { level: 1 })).toHaveTextContent('Sign-in with edu-ID failed');
    });
    await step('The message names the public_id to map, as an alert', async () => {
      await waitFor(() => expect(canvas.getByRole('alert')).toHaveTextContent('123456789'));
    });
    await step('The fragment is gone from the URL', async () => {
      await expect(window.location.hash).toBe('');
    });
  },
};
