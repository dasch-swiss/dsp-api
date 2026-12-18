import { EduIdApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { of } from 'rxjs';
import { expect, waitFor, within } from 'storybook/test';
import { EduIdClaimsComponent } from './edu-id-claims.component';

const meta: Meta<EduIdClaimsComponent> = {
  title: 'Pages / User Settings / edu-ID Claims',
  component: EduIdClaimsComponent,
};
export default meta;
type Story = StoryObj<EduIdClaimsComponent>;

const claims = {
  idToken: { sub: 'a1b2c3', public_id: '123456789', all_groups: ['staff', 'dasch-qa'] },
  accessToken: { scope: 'openid public_id', exp: 1797000000, email_verified: true, address: { country: 'CH' } },
  userInfo: { preferred_username: 'jdoe' },
  receivedAt: '2026-12-18T10:00:00Z',
};

const withClaims = (response: object | null) =>
  applicationConfig({ providers: [{ provide: EduIdApiService, useValue: { claims: () => of(response) } }] });

export const ShowsTheClaimsOfTheLastSignIn: Story = {
  name: 'Shows the claims of the ID token, the access token and userinfo',
  decorators: [withClaims(claims)],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);
    await step('Each source has a heading and a table named by it', async () => {
      await waitFor(() => expect(canvas.getAllByTestId('edu-id-claims-table')).toHaveLength(3));
      await expect(canvas.getByRole('table', { name: 'ID token' })).toBeInTheDocument();
      await expect(canvas.getByRole('table', { name: 'Access token' })).toBeInTheDocument();
      await expect(canvas.getByRole('table', { name: 'Userinfo' })).toBeInTheDocument();
    });
    await step('A string claim is shown as text, an array as formatted JSON', async () => {
      await expect(canvas.getByRole('cell', { name: '123456789' })).toBeInTheDocument();
      await expect(canvas.getByText(/"dasch-qa"/)).toBeInTheDocument();
    });
    await step('Numbers and booleans are shown as their JSON text, an object as formatted JSON', async () => {
      await expect(canvas.getByRole('cell', { name: '1797000000' })).toBeInTheDocument();
      await expect(canvas.getByRole('cell', { name: 'true' })).toBeInTheDocument();
      await expect(canvas.getByText(/"country": "CH"/)).toBeInTheDocument();
    });
  },
};

export const SaysWhenTheAccessTokenIsNotAJwt: Story = {
  name: 'Says that the access token has no claims when it is not a JWT',
  decorators: [withClaims({ ...claims, accessToken: undefined })],
  play: async ({ canvasElement }) => {
    const canvas = within(canvasElement);
    await waitFor(() => expect(canvas.getAllByTestId('edu-id-claims-table')).toHaveLength(2));
    await expect(canvas.getByTestId('edu-id-claims-not-jwt')).toHaveTextContent('not a JWT');
    await expect(canvas.queryByRole('table', { name: 'Access token' })).toBeNull();
  },
};

export const SaysWhenNoSignInIsRecorded: Story = {
  name: 'Says that no edu-ID sign-in is recorded',
  decorators: [withClaims(null)],
  play: async ({ canvasElement }) => {
    const canvas = within(canvasElement);
    await waitFor(() =>
      expect(canvas.getByRole('status')).toHaveTextContent('No edu-ID sign-in recorded since the server last started.')
    );
    await expect(canvas.getByTestId('edu-id-claims-empty')).toBeInTheDocument();
    await expect(canvas.queryByTestId('edu-id-claims-table')).toBeNull();
  },
};
