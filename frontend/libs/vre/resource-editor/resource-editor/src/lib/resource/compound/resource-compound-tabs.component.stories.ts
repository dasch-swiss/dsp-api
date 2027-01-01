import { provideRouter } from '@angular/router';
import { ReadResource, StringLiteralV2 } from '@dasch-swiss/dsp-js';
import { ProjectApiService, ResourceLegalV2ApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AppConfigService, DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { DspResource, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { ProjectDataRightsService } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { delay, NEVER, of } from 'rxjs';
import { expect, waitFor } from 'storybook/test';

import { PropertiesDisplayService } from '../../properties/properties-display/property-value/properties-display.service';
import { RegionService } from '../../representation/region.service';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { makeEntityInfo, makePropEntry, makeTextPropDef, makeTextValue } from '../../resource-stories.helper';
import { CompoundService } from './compound.service';
import { ResourceCompoundTabsComponent } from './resource-compound-tabs.component';

const makeResource = (): DspResource => {
  const titlePropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';
  const descriptionPropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasDescription';
  const titleDef = makeTextPropDef(titlePropId, 'Title');
  const descriptionDef = makeTextPropDef(descriptionPropId, 'Description');
  const propEntries = [makePropEntry(titleDef, 0), makePropEntry(descriptionDef, 1)];

  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/1';
  res.type = 'http://api.dasch.swiss/ontology/knora-api/v2#StillImageRepresentation';
  res.label = 'My Storybook Compound';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = 'CR';
  res.creationDate = '2024-03-15T10:30:00Z';
  res.properties = {
    [titlePropId]: [makeTextValue('http://rdfh.ch/value/title-1', 'My Storybook Compound')],
    [descriptionPropId]: [
      makeTextValue('http://rdfh.ch/value/desc-1', 'A sample compound resource for Storybook previews.'),
    ],
  };
  res.entityInfo = makeEntityInfo(res.type, propEntries, 'Still Image Representation');
  return generateDspResource(res);
};

const makeRegion = (id: string, label: string): DspResource => {
  const res = new ReadResource();
  res.id = id;
  res.label = label;
  res.type = 'http://api.knora.org/ontology/knora-api/v2#Region';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = 'CR';
  res.versionArkUrl = `http://ark.example/${encodeURIComponent(id)}`;
  res.properties = {};
  res.entityInfo = makeEntityInfo(res.type, [], 'Region');
  return generateDspResource(res);
};

const sharedProviders = [
  provideRouter([{ path: '**', component: class {} }]),
  {
    provide: AppConfigService,
    useValue: { dspApiConfig: { apiUrl: '' }, dspAppConfig: { iriBase: 'http://rdfh.ch' } },
  },
  {
    provide: ProjectApiService,
    useValue: { get: () => of({ project: { id: '', shortcode: '0001', shortname: 'test', longname: 'Test' } }) },
  },
  { provide: PropertiesDisplayService, useClass: PropertiesDisplayService },
  { provide: CompoundService, useValue: { incomingResource$: of(undefined) } },
  {
    provide: ResourceFetcherService,
    useValue: {
      reload: () => {},
      scrollToTop: () => {},
      incomingResourceGone$: NEVER,
      attachedUser$: of(null),
      userCanEdit$: of(false),
      userCanDelete$: of(false),
      descriptionsEnabled$: of(false),
    },
  },
  {
    provide: DspApiConnectionToken,
    useValue: {
      v2: {
        search: { doSearchIncomingLinks: () => of({ resources: [], mayHaveMoreResults: false }) },
      },
    },
  },
  // Stubs for the embedded app-resource-rights-statement-container (data-side rights statement).
  { provide: ProjectDataRightsService, useValue: { forProject: () => of({ defaultDataAuthorship: [] }) } },
  { provide: ResourceLegalV2ApiService, useValue: { updateResourceAuthorship: () => of(undefined) } },
  { provide: UserService, useValue: { user$: of(null) } },
  { provide: NotificationService, useValue: { openSnackBar: () => {} } },
];

const literal = (language: string, value: string): StringLiteralV2 => ({ language, value }) as StringLiteralV2;

/**
 * The incoming representation shown in the second tab, modelled on the DEV-7043 report: a
 * German-authored `Bild Original` class whose resource label is the bulk-import placeholder
 * `[Image #1]`, viewed with the Storybook UI in English.
 *
 * `classLabels` is what varies between the stories below — it is the per-language array the
 * ontology cache really holds (it fetches with `allLanguages=true`), and the tab label is
 * resolved from it, not from the single-language `label`.
 */
const makeIncomingResource = (classLabels: StringLiteralV2[]): DspResource => {
  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/incoming-1';
  res.type = 'http://api.dasch.swiss/ontology/knora-api/v2#StillImageRepresentation';
  res.label = '[Image #1]';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = 'CR';
  res.creationDate = '2024-03-15T10:30:00Z';
  res.properties = {};
  res.entityInfo = makeEntityInfo(res.type, [], classLabels[0]?.value ?? '', classLabels);
  return generateDspResource(res);
};

const incomingResourceStory = (classLabels: StringLiteralV2[]) => ({
  decorators: [
    applicationConfig({
      providers: [
        ...sharedProviders,
        // Angular resolves the last provider for a token, so this replaces the
        // `incomingResource$: of(undefined)` stub in `sharedProviders`.
        { provide: CompoundService, useValue: { incomingResource$: of(makeIncomingResource(classLabels)) } },
        {
          provide: RegionService,
          useValue: { regions$: of([]), regionsLoading$: of(false), selectedRegion$: of(null), showRegions: () => {} },
        },
      ],
    }),
  ],
  args: { resource: makeResource() },
});

const tabLabels = (canvasElement: HTMLElement) =>
  Array.from(canvasElement.querySelectorAll('.mat-mdc-tab')).map(t => t.textContent?.trim());

const waitForBothTabs = async (canvasElement: HTMLElement) =>
  waitFor(
    () => {
      expect(canvasElement.querySelectorAll('.mat-mdc-tab').length).toBe(2);
    },
    { timeout: 3000 }
  );

const meta: Meta<ResourceCompoundTabsComponent> = {
  title: 'Resource Editor / Resource / Compound / Compound Tabs',
  component: ResourceCompoundTabsComponent,
  argTypes: {
    resource: {
      description: 'The compound resource whose properties and annotations are shown in tabs.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourceCompoundTabsComponent>;

export const PropertiesTab: Story = {
  name: 'Shows properties tab with no incoming resource and no region annotations',
  decorators: [
    applicationConfig({
      providers: [
        ...sharedProviders,
        {
          provide: RegionService,
          useValue: { regions$: of([]), regionsLoading$: of(false), selectedRegion$: of(null), showRegions: () => {} },
        },
      ],
    }),
  ],
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Tab group is rendered', async () => {
      await expect(canvasElement.querySelector('mat-tab-group')).not.toBeNull();
    });
    await step('Only the properties tab is visible', async () => {
      const tabs = canvasElement.querySelectorAll('.mat-mdc-tab');
      await expect(tabs.length).toBe(1);
    });
  },
};

export const WithRegions: Story = {
  name: 'Shows annotations tab when regions are present',
  decorators: [
    applicationConfig({
      providers: [
        ...sharedProviders,
        {
          provide: RegionService,
          useValue: {
            regions$: of([
              makeRegion('http://rdfh.ch/region/1', 'Region 1'),
              makeRegion('http://rdfh.ch/region/2', 'Region 2'),
            ]).pipe(delay(0)),
            regionsLoading$: of(false),
            selectedRegion$: of(null),
            highlightedRegionClicked$: of(null),
            showRegions: () => {},
            selectRegion: () => {},
            setHighlightedRegionClicked: () => {},
            updateRegions$: () => of(undefined),
          },
        },
      ],
    }),
  ],
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Annotations tab appears after regions are loaded', async () => {
      await waitFor(
        () => {
          const tabs = canvasElement.querySelectorAll('.mat-mdc-tab');
          expect(tabs.length).toBe(2);
        },
        { timeout: 3000 }
      );
    });
  },
};

export const IncomingResourceTabUsesClassLabelInUiLanguage: Story = {
  name: 'Labels the representation tab with the ontology class label in the UI language',
  ...incomingResourceStory([literal('de', 'Bild Original'), literal('en', 'Original image')]),
  play: async ({ canvasElement, step }) => {
    await step('The representation tab appears next to the properties tab', async () => {
      await waitForBothTabs(canvasElement);
    });

    await step('It carries the English class label, not the German one', async () => {
      await expect(tabLabels(canvasElement)).toEqual(['Properties', 'Original image']);
    });
  },
};

export const IncomingResourceTabFallsBackToAuthoredLanguage: Story = {
  name: 'Falls back to the authored class label when the ontology has no variant for the UI language',
  ...incomingResourceStory([literal('de', 'Bild Original')]),
  play: async ({ canvasElement, step }) => {
    await step('The representation tab appears next to the properties tab', async () => {
      await waitForBothTabs(canvasElement);
    });

    await step('It keeps the German class label rather than dropping the information', async () => {
      await expect(tabLabels(canvasElement)).toEqual(['Properties', 'Bild Original']);
    });
  },
};

export const IncomingResourceTabFallsBackToTranslatedLabel: Story = {
  name: 'Falls back to the translated generic label when the class has no label at all',
  ...incomingResourceStory([]),
  play: async ({ canvasElement, step }) => {
    await step('The representation tab appears next to the properties tab', async () => {
      await waitForBothTabs(canvasElement);
    });

    await step('It shows the translated generic label instead of a blank tab', async () => {
      await expect(tabLabels(canvasElement)).toEqual(['Properties', 'Representation']);
    });
  },
};
