import { ReadProject } from '@dasch-swiss/dsp-js';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { Observable, of, throwError } from 'rxjs';
import { expect, within } from 'storybook/test';
import { ProjectPageService } from '../../project-page.service';
import { makeProjectPageServiceStub, makeReadProject, STORY_PROVIDERS } from '../../stories.helpers';
import { ResourceDescriptionsSettingsComponent } from './resource-descriptions-settings.component';

const providers = (currentProject$: Observable<ReadProject>) => [
  ...STORY_PROVIDERS,
  { provide: ProjectPageService, useValue: makeProjectPageServiceStub({ currentProject$ }) },
  {
    provide: AdminAPIApiService,
    useValue: { putAdminProjectsIriProjectiriResourceDescriptions: () => of({}) },
  },
];

const meta: Meta<ResourceDescriptionsSettingsComponent> = {
  title: 'Pages / Project / Settings Tab / Resource Descriptions / Resource Descriptions Toggle',
  component: ResourceDescriptionsSettingsComponent,
};
export default meta;
type Story = StoryObj<ResourceDescriptionsSettingsComponent>;

export const Off: Story = {
  name: 'Shows the toggle off when the project has descriptions switched off',
  decorators: [
    applicationConfig({
      providers: providers(of(makeReadProject({ resourceDescriptionsEnabled: false }))),
    }),
  ],
  play: async ({ canvasElement }) => {
    await expect(within(canvasElement).getByRole('switch')).not.toBeChecked();
  },
};

export const On: Story = {
  name: 'Shows the toggle on when the project has descriptions switched on',
  decorators: [
    applicationConfig({
      providers: providers(of(makeReadProject({ resourceDescriptionsEnabled: true }))),
    }),
  ],
  play: async ({ canvasElement }) => {
    await expect(within(canvasElement).getByRole('switch')).toBeChecked();
  },
};

export const LoadError: Story = {
  name: 'Shows an error and no toggle when the project cannot be read',
  decorators: [
    applicationConfig({
      providers: providers(throwError(() => new Error('boom'))),
    }),
  ],
  play: async ({ canvasElement }) => {
    const canvas = within(canvasElement);
    await expect(canvas.getByRole('alert')).toBeInTheDocument();
    await expect(canvas.queryByRole('switch')).not.toBeInTheDocument();
  },
};
