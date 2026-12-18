import { KnoraApiConfig } from '@dasch-swiss/dsp-js';
import { AppConfigService } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { of } from 'rxjs';
import { expect, fireEvent, userEvent, waitFor, within } from 'storybook/test';

import { HEADER_BASE_PROVIDERS } from '../header-stories.helper';
import { UserMenuComponent } from './user-menu.component';

const meta: Meta<UserMenuComponent> = {
  title: 'Shared / Header / User Menu',
  component: UserMenuComponent,
};
export default meta;
type Story = StoryObj<UserMenuComponent>;

export const LoggedOut: Story = {
  name: 'Shows login icon when user is not logged in',
  decorators: [
    applicationConfig({
      providers: [
        ...HEADER_BASE_PROVIDERS,
        { provide: UserService, useValue: { isLoggedIn$: of(false), user$: of(null), isSysAdmin$: of(false) } },
      ],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    await step('User menu component is rendered', async () => {
      await expect(canvasElement.querySelector('app-user-menu')).not.toBeNull();
    });
  },
};

export const LoggedIn: Story = {
  name: 'Shows user avatar when user is logged in',
  decorators: [
    applicationConfig({
      providers: [
        ...HEADER_BASE_PROVIDERS,
        {
          provide: UserService,
          useValue: {
            isLoggedIn$: of(true),
            user$: of({ username: 'john.doe', givenName: 'John', familyName: 'Doe' }),
            isSysAdmin$: of(false),
          },
        },
      ],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    await step('User menu component is rendered', async () => {
      await expect(canvasElement.querySelector('app-user-menu')).not.toBeNull();
    });
  },
};

const LOGGED_OUT_USER_SERVICE = {
  provide: UserService,
  useValue: { isLoggedIn$: of(false), user$: of(null), isSysAdmin$: of(false) },
};

const appConfigWithEduIdLogin = (allowEduIdLogin: boolean) => ({
  provide: AppConfigService,
  useValue: {
    dspConfig: { production: false, environment: 'dev', release: '0.0.0', color: 'accent' },
    dspApiConfig: new KnoraApiConfig('https', 'api.example.com'),
    dspFeatureFlagsConfig: { allowEraseProjects: false, allowEduIdLogin },
  },
});

const field = (dataCy: string) => document.body.querySelector<HTMLInputElement>(`[data-cy="${dataCy}"] input`);

const loginFormIsReachableByKeyboard: NonNullable<Story['play']> = async ({ canvasElement, step }) => {
  await step('Open the login menu with the keyboard', async () => {
    within(canvasElement).getByTestId('login-button').focus();
    await userEvent.keyboard('{Enter}');
    await waitFor(() => expect(within(document.body).getByRole('menu')).toBeInTheDocument());
  });
  await step('Tab moves to the username field and the menu stays open', async () => {
    await userEvent.tab();
    await expect(field('username-input')).toHaveFocus();
    await expect(within(document.body).getByRole('menu')).toBeInTheDocument();
  });
  await step('Tab moves to the password field and the menu stays open', async () => {
    await userEvent.tab();
    await expect(field('password-input')).toHaveFocus();
    await expect(within(document.body).getByRole('menu')).toBeInTheDocument();
  });
};

export const OffersEduIdSignInWhenEnabled: Story = {
  name: 'Offers sign-in with edu-ID below the login form when the flag is on',
  decorators: [
    applicationConfig({
      providers: [...HEADER_BASE_PROVIDERS, LOGGED_OUT_USER_SERVICE, appConfigWithEduIdLogin(true)],
    }),
  ],
  play: async context => {
    await loginFormIsReachableByKeyboard(context);
    await context.step('Tab from the login button reaches the edu-ID button and the menu stays open', async () => {
      within(document.body).getByTestId('submit-button').focus();
      await userEvent.tab();
      await expect(within(document.body).getByRole('button', { name: 'Sign in with edu-ID' })).toHaveFocus();
      await expect(within(document.body).getByRole('menu')).toBeInTheDocument();
    });
    await context.step('Escape on the edu-ID button closes the menu', async () => {
      fireEvent.keyDown(within(document.body).getByTestId('edu-id-login-button'), { key: 'Escape', keyCode: 27 });
      await waitFor(() => expect(within(document.body).queryByRole('menu')).toBeNull());
    });
  },
};

export const HidesEduIdSignInWhenDisabled: Story = {
  name: 'Offers no sign-in with edu-ID when the flag is off',
  decorators: [
    applicationConfig({
      providers: [...HEADER_BASE_PROVIDERS, LOGGED_OUT_USER_SERVICE, appConfigWithEduIdLogin(false)],
    }),
  ],
  play: async context => {
    await loginFormIsReachableByKeyboard(context);
    await context.step('The edu-ID button is not offered', async () => {
      await expect(within(document.body).queryByTestId('edu-id-login-button')).toBeNull();
    });
  },
};
