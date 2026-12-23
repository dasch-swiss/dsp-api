import { Constants, ReadResource, ResourcePropertyDefinition } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { NEVER, of } from 'rxjs';
import { expect } from 'storybook/test';

import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { makeEntityInfo, makePropEntry, makeTextPropDef, makeTextValue } from '../../resource-stories.helper';
import { PropertiesDisplayComponent } from './properties-display.component';
import { PropertiesDisplayService } from './property-value/properties-display.service';

const makeResource = (): DspResource =>
  ({
    res: {
      id: 'http://rdfh.ch/resource/1',
      type: 'http://example.org/Thing',
      label: 'Test Resource',
      attachedToProject: 'http://rdfh.ch/projects/test',
      attachedToUser: 'http://rdfh.ch/users/test',
      userHasPermission: 'CR',
      properties: {},
      entityInfo: { classes: {} },
    },
    resProps: [],
    incomingAnnotations: [],
  }) as unknown as DspResource;

const fetcherStub = (descriptionsEnabled = false) => ({
  reload: () => {},
  descriptionsEnabled$: of(descriptionsEnabled),
  incomingResourceGone$: NEVER,
});

const makeResourceWithDescription = (withDescription: boolean): DspResource => {
  const descriptionDef = makeTextPropDef(Constants.HasDescription, 'Description') as ResourcePropertyDefinition;
  descriptionDef.subPropertyOf = [];
  const titleId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';
  const titleDef = makeTextPropDef(titleId, 'Title');

  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/1';
  res.type = 'http://0.0.0.0:3333/ontology/0001/example/v2#Thing';
  res.label = 'Test Resource';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = 'CR';
  res.properties = {
    [titleId]: [makeTextValue('http://rdfh.ch/value/title-1', 'A title')],
    ...(withDescription && {
      [Constants.HasDescription]: [makeTextValue('http://rdfh.ch/value/desc-1', 'A description')],
    }),
  };
  // Description declared last: the property list must still put it first.
  res.entityInfo = makeEntityInfo(res.type, [makePropEntry(titleDef, 1), makePropEntry(descriptionDef, 2)]);
  return generateDspResource(res);
};

const showingAllProperties = (descriptionsEnabled: boolean) =>
  applicationConfig({
    providers: [
      { provide: ResourceFetcherService, useValue: fetcherStub(descriptionsEnabled) },
      {
        provide: PropertiesDisplayService,
        useValue: {
          showAllProperties$: of(true),
          showComments$: of(false),
          toggleShowProperties: () => {},
          toggleShowComments: () => {},
        },
      },
    ],
  });

const firstRowId = (canvasElement: HTMLElement) =>
  canvasElement.querySelector('app-property-row')?.getAttribute('data-cy');

const meta: Meta<PropertiesDisplayComponent> = {
  title: 'Resource Editor / 4. Properties / Resource Default Tabs / Properties Display / Properties Display',
  component: PropertiesDisplayComponent,
  decorators: [
    applicationConfig({
      providers: [
        {
          provide: DspApiConnectionToken,
          useValue: {
            v2: {
              search: { doSearchIncomingLinks: () => of({ resources: [], mayHaveMoreResults: false }) },
              onto: { getOntology: () => of({}) },
            },
          },
        },
        { provide: ResourceFetcherService, useValue: fetcherStub() },
        {
          provide: PropertiesDisplayService,
          useValue: {
            showAllProperties$: of(false),
            showComments$: of(false),
            toggleShowProperties: () => {},
            toggleShowComments: () => {},
          },
        },
      ],
    }),
  ],
  argTypes: {
    resource: {
      description: 'The DSP resource whose properties are displayed.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
    linkToNewTab: {
      description: 'Optional IRI to open links in a new tab.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
    parentResourceId: {
      description: 'IRI of the parent resource when displayed in compound context.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<PropertiesDisplayComponent>;

export const NoProperties: Story = {
  name: 'Shows info message when resource has no editable properties',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Property row is rendered', async () => {
      const row = canvasElement.querySelector('app-property-row');
      await expect(row).not.toBeNull();
    });
    await step('Standoff links component is rendered', async () => {
      const standoff = canvasElement.querySelector('app-standoff-links-property');
      await expect(standoff).not.toBeNull();
    });
  },
};

export const SwitchedOnWithoutDescription: Story = {
  name: 'Shows an empty Description row first when descriptions are switched on',
  decorators: [showingAllProperties(true)],
  args: { resource: makeResourceWithDescription(false) },
  play: async ({ canvasElement }) => {
    await expect(firstRowId(canvasElement)).toBe(`row-${Constants.HasDescription}`);
  },
};

export const SwitchedOffWithDescription: Story = {
  name: 'Shows an existing description first when descriptions are switched off',
  decorators: [showingAllProperties(false)],
  args: { resource: makeResourceWithDescription(true) },
  play: async ({ canvasElement }) => {
    await expect(firstRowId(canvasElement)).toBe(`row-${Constants.HasDescription}`);
  },
};

export const SwitchedOffWithoutDescription: Story = {
  name: 'Hides the Description row when descriptions are switched off and none exists',
  decorators: [showingAllProperties(false)],
  args: { resource: makeResourceWithDescription(false) },
  play: async ({ canvasElement }) => {
    await expect(canvasElement.querySelector(`[data-cy="row-${Constants.HasDescription}"]`)).toBeNull();
  },
};
