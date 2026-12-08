import { provideRouter } from '@angular/router';
import { Constants, ReadDocumentFileValue, ReadResource } from '@dasch-swiss/dsp-js';
import { ProjectApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { AppConfigService, DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { of } from 'rxjs';
import { expect } from 'storybook/test';

import { RepresentationService } from '../../representation/representation.service';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import {
  DEFAULT_HAS_PERMISSIONS,
  dspApiConnectionStub,
  makeEntityInfo,
  makePropEntry,
  makeTextPropDef,
  makeTextValue,
  resourceFetcherServiceStub,
  withheldFileValue,
} from '../../resource-stories.helper';
import { STORY_PDF_URL, waitForPdfPainted } from '../../stories.helpers';
import { ResourcePdfComponent } from './resource-pdf.component';

const makeResource = (permission = 'CR'): DspResource => {
  const titlePropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasTitle';
  const descriptionPropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasDescription';
  const titleDef = makeTextPropDef(titlePropId, 'Title');
  const descriptionDef = makeTextPropDef(descriptionPropId, 'Description');
  const propEntries = [makePropEntry(titleDef, 0), makePropEntry(descriptionDef, 1)];

  const fileValue = {
    type: Constants.DocumentFileValue,
    fileUrl: STORY_PDF_URL,
    filename: 'document.pdf',
    userHasPermission: 'RV',
    copyrightHolder: null,
    authorship: [],
    license: null,
  } as unknown as ReadDocumentFileValue;

  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/1';
  res.type = 'http://api.dasch.swiss/ontology/knora-api/v2#DocumentRepresentation';
  res.label = 'My Storybook PDF';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = permission;
  res.hasPermissions = DEFAULT_HAS_PERMISSIONS;
  res.creationDate = '2024-03-15T10:30:00Z';
  res.properties = {
    [Constants.HasDocumentFileValue]: [fileValue],
    [titlePropId]: [makeTextValue('http://rdfh.ch/value/title-1', 'My Storybook PDF', permission)],
    [descriptionPropId]: [
      makeTextValue('http://rdfh.ch/value/desc-1', 'A sample PDF resource for Storybook previews.', permission),
    ],
  };
  res.entityInfo = makeEntityInfo(res.type, propEntries, 'Document Representation');
  return generateDspResource(res);
};

/**
 * Same resource, but its file value is withheld: `getFileValue()` returns `null` while the
 * resource stays viewable. The class still declares the `HasDocumentFileValue` cardinality,
 * which is what routes it to this wrapper rather than to the plain view (DEV-7072).
 */
const makeResourceWithheldFile = (): DspResource =>
  generateDspResource(withheldFileValue(makeResource().res, Constants.HasDocumentFileValue));

const meta: Meta<ResourcePdfComponent> = {
  title: 'Resource Editor / Resource / PDF',
  component: ResourcePdfComponent,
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
          useValue: { get: () => of({ project: { id: '', shortcode: '0001', shortname: 'test', longname: 'Test' } }) },
        },
        { provide: ResourceFetcherService, useValue: resourceFetcherServiceStub() },
        {
          provide: RepresentationService,
          useValue: { getFileInfo: () => of({ originalFilename: 'document.pdf' }), downloadProjectFile: () => {} },
        },
        { provide: NotificationService, useValue: { openSnackBar: () => {} } },
        {
          provide: AdminAPIApiService,
          useValue: { getAdminProjectsShortcodeProjectshortcodeLegalInfoLicenses: () => of({ data: [] }) },
        },
        { provide: DspApiConnectionToken, useValue: dspApiConnectionStub },
      ],
    }),
  ],
  argTypes: {
    resource: {
      description: 'The PDF resource to display.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourcePdfComponent>;

export const Editable: Story = {
  name: 'Shows PDF resource with header, legal info, representation and properties tab when user can edit (CR permission)',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Resource header is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-header')).not.toBeNull();
    });
    await step('PDF viewer is rendered', async () => {
      await expect(canvasElement.querySelector('app-pdf-document')).not.toBeNull();
    });
    await step('PDF page is painted', async () => {
      await waitForPdfPainted(canvasElement);
    });
  },
};

export const ReadOnly: Story = {
  name: 'Shows restriction banner when user has read-only permission (RV)',
  args: { resource: makeResource('RV') },
  play: async ({ canvasElement, step }) => {
    await step('Restriction banner is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction')).not.toBeNull();
    });
    await step('PDF page is painted', async () => {
      await waitForPdfPainted(canvasElement);
    });
  },
};

export const WithheldFileValue: Story = {
  name: 'Shows the restricted notice instead of the viewer when the file value is withheld',
  args: { resource: makeResourceWithheldFile() },
  play: async ({ canvasElement, step }) => {
    await step('Restricted notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Viewer is not rendered', async () => {
      await expect(canvasElement.querySelector('app-pdf-document')).toBeNull();
    });
    await step('Legal panel is not rendered, so it never receives a null file value', async () => {
      await expect(canvasElement.querySelector('app-resource-legal')).toBeNull();
    });
  },
};

export const RestrictedResourceWithWithheldFile: Story = {
  name: 'Shows only the no-permission notice when the resource is restricted (RV) and its file is withheld',
  args: {
    resource: (() => {
      const res = withheldFileValue(makeResource('RV').res, Constants.HasDocumentFileValue);
      res.userHasPermission = 'RV';
      return generateDspResource(res);
    })(),
  },
  play: async ({ canvasElement, step }) => {
    await step('No-permission notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Lower-quality restriction banner is not rendered, so the two messages never contradict', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction')).toBeNull();
    });
  },
};
