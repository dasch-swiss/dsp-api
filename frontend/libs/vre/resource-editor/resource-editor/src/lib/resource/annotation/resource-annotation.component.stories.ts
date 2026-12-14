import { provideRouter } from '@angular/router';
import { Constants, ReadLinkValue, ReadResource, ReadStillImageFileValue } from '@dasch-swiss/dsp-js';
import { ProjectApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AppConfigService, DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, type Meta, moduleMetadata, type StoryObj } from '@storybook/angular';
import { of } from 'rxjs';
import { expect } from 'storybook/test';

import { RepresentationService } from '../../representation/representation.service';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import {
  DEFAULT_HAS_PERMISSIONS,
  makeEntityInfo,
  makePropEntry,
  makeTextPropDef,
  makeTextValue,
  resourceFetcherServiceStub,
} from '../../resource-stories.helper';
import { STORY_IIIF_BASE_URL, STORY_IMAGE_URL, storyGetIiifImageInfo } from '../../stories.helpers';
import { OpenSeaDragonService } from '../still-image/open-sea-dragon.service';
import { OsdDrawerService } from '../still-image/osd-drawer.service';
import { ResourceAnnotationComponent } from './resource-annotation.component';

const IMAGE_IRI = 'http://rdfh.ch/resource/image-1';

const makeImageResource = (filePermission: string | null = 'CR'): ReadResource =>
  ({
    id: IMAGE_IRI,
    attachedToProject: 'http://rdfh.ch/projects/0001',
    attachedToUser: 'http://rdfh.ch/users/test',
    userHasPermission: 'CR',
    properties:
      filePermission === null
        ? {}
        : {
            [Constants.HasStillImageFileValue]: [
              {
                type: Constants.StillImageFileValue,
                id: 'http://rdfh.ch/value/image-1',
                fileUrl: STORY_IMAGE_URL,
                iiifBaseUrl: STORY_IIIF_BASE_URL,
                filename: '1awyJYmiA5Z-FQ9xDcEh2Hi.jp2',
                dimX: 1333,
                dimY: 1815,
                userHasPermission: filePermission,
              } as unknown as ReadStillImageFileValue,
            ],
          },
  }) as unknown as ReadResource;

const makeResource = (permission = 'CR'): DspResource => {
  const titlePropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';
  const descriptionPropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasDescription';
  const titleDef = makeTextPropDef(titlePropId, 'Title');
  const descriptionDef = makeTextPropDef(descriptionPropId, 'Description');
  const propEntries = [makePropEntry(titleDef, 0), makePropEntry(descriptionDef, 1)];

  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/annotation-1';
  res.type = 'http://api.knora.org/ontology/knora-api/v2#Region';
  res.label = 'My Storybook Annotation';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = permission;
  res.hasPermissions = DEFAULT_HAS_PERMISSIONS;
  res.creationDate = '2024-03-15T10:30:00Z';
  res.versionArkUrl = 'ark:/99999/1/annotation';
  res.properties = {
    [titlePropId]: [makeTextValue('http://rdfh.ch/value/title-1', 'My Storybook Annotation', permission)],
    [descriptionPropId]: [
      makeTextValue('http://rdfh.ch/value/desc-1', 'A sample annotation for Storybook previews.', permission),
    ],
    [Constants.IsRegionOfValue]: [{ linkedResourceIri: IMAGE_IRI } as unknown as ReadLinkValue],
  };
  res.entityInfo = makeEntityInfo(res.type, propEntries, 'Region');
  return generateDspResource(res);
};

const dspApiStub = (imageResource: ReadResource) => ({
  v2: {
    res: { getResource: () => of(imageResource) },
    search: {
      doSearchIncomingLinks: () => of({ resources: [], mayHaveMoreResults: false }),
      doExtendedSearch: () => of({ resources: [], mayHaveMoreResults: false }),
      doSearchIncomingRegions: () => of({ resources: [], mayHaveMoreResults: false }),
    },
  },
});

const withImage = (imageResource: ReadResource) =>
  applicationConfig({ providers: [{ provide: DspApiConnectionToken, useValue: dspApiStub(imageResource) }] });

const osdServiceStub = {
  viewer: {
    open: () => {},
    destroy: () => {},
    loadTilesWithAjax: false,
    addHandler: () => {},
    removeHandler: () => {},
  },
  onInit: () => {},
  drawing: false,
  toggleDrawing: () => {},
  zoom: () => {},
  createdRectangle$: of(),
};

const osdDrawerServiceStub = {
  onInit: () => {},
  update: () => {},
};

const meta: Meta<ResourceAnnotationComponent> = {
  title: 'Resource Editor / Resource / Annotation',
  component: ResourceAnnotationComponent,
  decorators: [
    moduleMetadata({
      providers: [
        { provide: OpenSeaDragonService, useValue: osdServiceStub },
        { provide: OsdDrawerService, useValue: osdDrawerServiceStub },
      ],
    }),
    applicationConfig({
      providers: [
        provideRouter([{ path: '**', component: class {} }]),
        {
          provide: AppConfigService,
          useValue: { dspApiConfig: { apiUrl: '' }, dspAppConfig: { iriBase: 'http://rdfh.ch' } },
        },
        {
          provide: ProjectApiService,
          useValue: { get: () => of({ project: { id: '', shortcode: '0001', shortname: 'test', longname: 'Test' } }) },
        },
        { provide: ResourceFetcherService, useValue: resourceFetcherServiceStub() },
        { provide: DspApiConnectionToken, useValue: dspApiStub(makeImageResource()) },
        {
          provide: RepresentationService,
          useValue: {
            downloadProjectFile: () => {},
            getFileInfo: () => of({ originalFilename: 'image.jp2' }),
            getIiifImageInfo: storyGetIiifImageInfo,
            getIngestOriginalUrl: () => of(''),
          },
        },
        { provide: NotificationService, useValue: { openSnackBar: () => {} } },
      ],
    }),
  ],
  argTypes: {
    resource: {
      description: 'The annotation resource to display.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourceAnnotationComponent>;

export const Editable: Story = {
  name: 'Shows annotation resource with header and properties tab when user can edit (CR permission)',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Resource header is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-header')).not.toBeNull();
    });
    await step('Tab group is rendered', async () => {
      await expect(canvasElement.querySelector('mat-tab-group')).not.toBeNull();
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

export const RestrictedImageFile: Story = {
  name: "Shows restriction banner and the image when the region's values are viewable but its image file is at the restricted-view level (RV)",
  args: { resource: makeResource() },
  decorators: [withImage(makeImageResource('RV'))],
  play: async ({ canvasElement, step }) => {
    await step('Restriction banner is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction app-alert-info')).not.toBeNull();
    });
    await step('Image viewer is rendered', async () => {
      await expect(canvasElement.querySelector('app-still-image')).not.toBeNull();
    });
  },
};

export const WithheldImageFile: Story = {
  name: "Shows the no-permission notice when the region's image is viewable but its file is withheld",
  args: { resource: makeResource() },
  decorators: [withImage(makeImageResource(null))],
  play: async ({ canvasElement, step }) => {
    await step('No-permission notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Image viewer is not rendered, so no misleading image error shows', async () => {
      await expect(canvasElement.querySelector('app-still-image')).toBeNull();
    });
    await step('Restriction banner is not rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction app-alert-info')).toBeNull();
    });
  },
};

export const HiddenImage: Story = {
  name: 'Shows the no-permission notice when the image is hidden, so the region comes without its link to it',
  args: {
    resource: (() => {
      // dsp-api leaves out a link value whose target the user may not see.
      const resource = makeResource();
      delete resource.res.properties[Constants.IsRegionOfValue];
      return resource;
    })(),
  },
  play: async ({ canvasElement, step }) => {
    await step('No-permission notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Neither the image viewer nor the generic load error is rendered', async () => {
      await expect(canvasElement.querySelector('app-still-image')).toBeNull();
      await expect(canvasElement.querySelector('app-representation-error-message')).toBeNull();
    });
  },
};
