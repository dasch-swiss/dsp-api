import { provideRouter } from '@angular/router';
import { Constants, ReadAudioFileValue, ReadIntervalValue, ReadLinkValue, ReadResource } from '@dasch-swiss/dsp-js';
import { ProjectApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { AppConfigService, DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, type Meta, moduleMetadata, type StoryObj } from '@storybook/angular';
import { of, Subject } from 'rxjs';
import { expect } from 'storybook/test';

import { RepresentationService } from '../../representation/representation.service';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { SegmentsService } from '../../representation/segments/segments.service';
import {
  addDescriptionToResource,
  DEFAULT_HAS_PERMISSIONS,
  makeEntityInfo,
  makePropEntry,
  makeTextPropDef,
  makeTextValue,
  resourceFetcherServiceStub,
} from '../../resource-stories.helper';
import { STORY_AUDIO_URL } from '../../stories.helpers';
import { ResourceAudioSegmentComponent } from './resource-audio-segment.component';

const AUDIO_IRI = 'http://rdfh.ch/resource/audio-1';
const IS_AUDIO_SEGMENT_OF_VALUE = 'http://api.knora.org/ontology/knora-api/v2#isAudioSegmentOfValue';
const HAS_SEGMENT_BOUNDS = 'http://api.knora.org/ontology/knora-api/v2#hasSegmentBounds';

const makeAudioResource = (filePermission = 'CR'): ReadResource =>
  ({
    id: AUDIO_IRI,
    attachedToProject: 'http://rdfh.ch/projects/0001',
    attachedToUser: 'http://rdfh.ch/users/test',
    userHasPermission: 'CR',
    properties: {
      [Constants.HasAudioFileValue]: [
        {
          type: Constants.AudioFileValue,
          id: 'http://rdfh.ch/value/audio-1',
          fileUrl: STORY_AUDIO_URL,
          filename: 'audio.mp3',
          userHasPermission: filePermission,
        } as unknown as ReadAudioFileValue,
      ],
    },
  }) as unknown as ReadResource;

/**
 * Parent audio whose file value is withheld: the resource itself is viewable but
 * Constants.HasAudioFileValue is absent, so `getFileValue()` returns `null` (DEV-7016).
 */
const makeAudioResourceWithoutFile = (): ReadResource =>
  ({
    id: AUDIO_IRI,
    attachedToProject: 'http://rdfh.ch/projects/0869',
    attachedToUser: 'http://rdfh.ch/users/test',
    userHasPermission: 'V',
    properties: {},
  }) as unknown as ReadResource;

const dspApiStub = (parentResource: ReadResource) => ({
  v2: {
    res: { getResource: () => of(parentResource) },
    search: {
      doSearchIncomingLinks: () => of({ resources: [], mayHaveMoreResults: false }),
      doExtendedSearch: () => of({ resources: [], mayHaveMoreResults: false }),
      doSearchIncomingRegions: () => of({ resources: [], mayHaveMoreResults: false }),
    },
  },
});

const makeResource = (permission = 'CR'): DspResource => {
  const titlePropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';
  const titleDef = makeTextPropDef(titlePropId, 'Title');
  const propEntries = [makePropEntry(titleDef, 0)];

  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/audio-segment-1';
  res.type = 'http://api.knora.org/ontology/knora-api/v2#AudioSegment';
  res.label = 'My Storybook Audio Segment';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = permission;
  res.hasPermissions = DEFAULT_HAS_PERMISSIONS;
  res.creationDate = '2024-03-15T10:30:00Z';
  res.versionArkUrl = 'ark:/99999/1/audio-segment';
  res.properties = {
    [titlePropId]: [makeTextValue('http://rdfh.ch/value/title-1', 'First verse', permission)],
    [IS_AUDIO_SEGMENT_OF_VALUE]: [{ linkedResourceIri: AUDIO_IRI } as unknown as ReadLinkValue],
    [HAS_SEGMENT_BOUNDS]: [{ start: 5, end: 20 } as unknown as ReadIntervalValue],
  };
  res.entityInfo = makeEntityInfo(res.type, propEntries, 'AudioSegment');
  return generateDspResource(addDescriptionToResource(res, permission));
};

const segmentsServiceStub: Partial<SegmentsService> = {
  segments: [],
  onInit: () => {},
  playSegment$: new Subject<any>().asObservable(),
  highlightSegment$: new Subject<any>().asObservable(),
};

const meta: Meta<ResourceAudioSegmentComponent> = {
  title: 'Resource Editor / Resource / Audio Segment',
  component: ResourceAudioSegmentComponent,
  decorators: [
    applicationConfig({
      providers: [
        provideRouter([{ path: '**', component: class {} }]),
        {
          provide: AppConfigService,
          useValue: { dspApiConfig: { apiUrl: '' }, dspAppConfig: { iriBase: 'http://rdfh.ch' } },
        },
        {
          provide: ProjectApiService,
          useValue: {
            get: () => of({ project: { id: '', shortcode: '0001', shortname: 'test', longname: 'Test' } }),
          },
        },
        { provide: ResourceFetcherService, useValue: resourceFetcherServiceStub() },
        { provide: DspApiConnectionToken, useValue: dspApiStub(makeAudioResource()) },
        {
          provide: RepresentationService,
          useValue: { getFileInfo: () => of({ originalFilename: 'audio.mp3' }), downloadProjectFile: () => {} },
        },
        { provide: NotificationService, useValue: { openSnackBar: () => {} } },
        {
          provide: AdminAPIApiService,
          useValue: { getAdminProjectsShortcodeProjectshortcodeLegalInfoLicenses: () => of({ data: [] }) },
        },
      ],
    }),
    moduleMetadata({
      providers: [{ provide: SegmentsService, useFactory: () => segmentsServiceStub }],
    }),
  ],
  argTypes: {
    resource: {
      description: 'The audio segment resource to display.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourceAudioSegmentComponent>;

export const Editable: Story = {
  name: 'Shows audio segment with header, audio player at start time and properties tab when user can edit (CR permission)',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Resource header is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-header')).not.toBeNull();
    });
    await step('Audio player is rendered', async () => {
      await expect(canvasElement.querySelector('app-audio')).not.toBeNull();
    });
  },
};

export const ReadOnly: Story = {
  name: 'Shows restriction banner when the user sees values at the restricted-view level (RV)',
  args: { resource: makeResource('RV') },
  play: async ({ canvasElement, step }) => {
    await step('Restriction banner is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction app-alert-info')).not.toBeNull();
    });
  },
};

export const WithheldParentFileValue: Story = {
  name: 'Shows a no-permission message instead of an endless spinner when the parent file value is withheld',
  args: { resource: makeResource() },
  decorators: [
    applicationConfig({
      providers: [{ provide: DspApiConnectionToken, useValue: dspApiStub(makeAudioResourceWithoutFile()) }],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    await step('No-permission message is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Neither the player nor a spinner is rendered', async () => {
      await expect(canvasElement.querySelector('app-audio')).toBeNull();
      await expect(canvasElement.querySelector('app-progress-indicator')).toBeNull();
    });
  },
};

export const RestrictedParentFile: Story = {
  name: 'Shows restriction banner when the user sees the parent audio file at the restricted-view level (RV)',
  args: { resource: makeResource() },
  decorators: [
    applicationConfig({
      providers: [{ provide: DspApiConnectionToken, useValue: dspApiStub(makeAudioResource('RV')) }],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    await step('Restriction banner is rendered although every value of the segment itself is visible', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction app-alert-info')).not.toBeNull();
    });
    await step('Player is still rendered', async () => {
      await expect(canvasElement.querySelector('app-audio')).not.toBeNull();
    });
  },
};

export const HiddenParent: Story = {
  name: 'Shows the no-permission notice when the parent audio is hidden, so the segment comes without its link to it',
  args: {
    resource: (() => {
      // dsp-api leaves out a link value whose target the user may not see.
      const resource = makeResource();
      delete resource.res.properties[IS_AUDIO_SEGMENT_OF_VALUE];
      return resource;
    })(),
  },
  play: async ({ canvasElement, step }) => {
    await step('No-permission notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Player is not rendered', async () => {
      await expect(canvasElement.querySelector('app-audio')).toBeNull();
    });
  },
};
