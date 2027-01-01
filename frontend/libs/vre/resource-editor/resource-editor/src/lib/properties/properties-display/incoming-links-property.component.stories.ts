import { importProvidersFrom } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { RouterModule } from '@angular/router';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { NEVER, of } from 'rxjs';
import { expect } from 'storybook/test';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';

import { IncomingLinksPropertyComponent } from './incoming-links-property.component';
import { PropertiesDisplayService } from './property-value/properties-display.service';

const makeResource = () =>
  ({
    id: 'http://rdfh.ch/resource/1',
    type: 'http://example.org/Thing',
    label: 'Test Resource',
  }) as any;

const makeEmptySequence = () => ({ resources: [], mayHaveMoreResults: false });

const meta: Meta<IncomingLinksPropertyComponent> = {
  title:
    'Resource Editor / 4. Properties / Resource Default Tabs / Properties Display /Incoming, standoff / Incoming Links Property',
  component: IncomingLinksPropertyComponent,
  decorators: [
    applicationConfig({
      providers: [
        importProvidersFrom(RouterModule.forRoot([])),
        { provide: MatDialog, useValue: { open: () => {}, openDialogs: [] } },
        {
          provide: DspApiConnectionToken,
          useValue: { v2: { search: { doSearchIncomingLinks: () => of(makeEmptySequence()) } } },
        },
        { provide: ResourceFetcherService, useValue: { incomingResourceGone$: NEVER } },
        { provide: PropertiesDisplayService, useValue: { showAllProperties$: of(true), showComments$: of(false) } },
      ],
    }),
  ],
  argTypes: {
    resource: {
      description: 'The resource whose incoming links are fetched and displayed.',
      table: { type: { summary: 'ReadResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<IncomingLinksPropertyComponent>;

export const NoIncomingLinks: Story = {
  name: 'Hides incoming links row when there are none, even with all properties shown',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('No property row is rendered', async () => {
      const row = canvasElement.querySelector('.property-row');
      await expect(row).toBeNull();
    });
  },
};
