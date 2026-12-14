import { Constants, ReadResource, ReadValue } from '@dasch-swiss/dsp-js';
import { type Meta, type StoryObj } from '@storybook/angular';
import { expect, userEvent } from 'storybook/test';

import { ResourceRestrictionComponent } from './resource-restriction.component';

const TITLE = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';

const makeResource = (resourcePermission: string, valuePermissions: Record<string, string>): ReadResource => {
  const res = new ReadResource();
  res.userHasPermission = resourcePermission;
  res.properties = Object.fromEntries(
    Object.entries(valuePermissions).map(([property, userHasPermission]) => [
      property,
      [{ type: Constants.TextValue, userHasPermission } as unknown as ReadValue],
    ])
  );
  return res;
};

const makeAudioWithFile = (filePermission: string): ReadResource => {
  const res = makeResource('V', {});
  res.properties = {
    [Constants.HasAudioFileValue]: [
      { type: Constants.AudioFileValue, userHasPermission: filePermission } as unknown as ReadValue,
    ],
  };
  return res;
};

const meta: Meta<ResourceRestrictionComponent> = {
  title: 'Resource Editor / 1. Meta information / Resource Restriction',
  component: ResourceRestrictionComponent,
  argTypes: {
    resource: {
      description:
        'The resource shown on the page; the banner shows when any of its values is at the restricted-view level.',
      table: { type: { summary: 'ReadResource' }, category: 'State' },
    },
    mediaResource: {
      description:
        "The resource whose file the page shows when it is not the resource itself (a region's image, a segment's media, a compound's current page); its file at the restricted-view level also shows the banner.",
      table: { type: { summary: 'ReadResource | null' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourceRestrictionComponent>;

export const ShowsBannerWhenAValueIsRestricted: Story = {
  name: 'Shows the banner with a close button when a value is at the restricted-view level (RV) on a viewable resource',
  args: { resource: makeResource('V', { [TITLE]: 'V', [Constants.HasStillImageFileValue]: 'RV' }) },
  play: async ({ canvasElement, step }) => {
    await step('Banner is rendered', async () => {
      await expect(canvasElement.querySelector('app-alert-info')).not.toBeNull();
    });
    await step('Close button hides the banner', async () => {
      const closeButton = canvasElement.querySelector<HTMLElement>('[data-cy="close-restricted-button"]');
      await expect(closeButton).not.toBeNull();
      await userEvent.click(closeButton!);
      await expect(canvasElement.querySelector('app-alert-info')).toBeNull();
    });
  },
};

export const HidesBannerWhenOnlyTheResourceIsRestricted: Story = {
  name: 'Shows no banner when the resource is restricted (RV) but every value is fully viewable',
  args: { resource: makeResource('RV', { [TITLE]: 'V' }) },
  play: async ({ canvasElement, step }) => {
    await step('Banner is not rendered', async () => {
      await expect(canvasElement.querySelector('app-alert-info')).toBeNull();
    });
  },
};

export const ShowsBannerWhenTheMediaFileIsRestricted: Story = {
  name: "Shows the banner when a segment's own values are viewable but the file it plays is at the restricted-view level (RV)",
  args: { resource: makeResource('V', { [TITLE]: 'V' }), mediaResource: makeAudioWithFile('RV') },
  play: async ({ canvasElement, step }) => {
    await step('Banner is rendered', async () => {
      await expect(canvasElement.querySelector('app-alert-info')).not.toBeNull();
    });
  },
};
