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
  addDescriptionToResource,
  DEFAULT_HAS_PERMISSIONS,
  dspApiConnectionStub,
  resourceFetcherServiceStub,
  withheldFileValue,
} from '../../resource-stories.helper';
import { ResourceDocumentComponent } from './resource-document.component';

const makeResource = (permission = 'CR'): DspResource => {
  const res = new ReadResource();
  res.id = 'http://rdfh.ch/resource/1';
  res.type = 'http://api.dasch.swiss/ontology/knora-api/v2#DocumentRepresentation';
  res.label = 'My Storybook Document';
  res.attachedToProject = 'http://rdfh.ch/projects/0001';
  res.attachedToUser = 'http://rdfh.ch/users/test';
  res.userHasPermission = permission;
  res.hasPermissions = DEFAULT_HAS_PERMISSIONS;
  res.creationDate = '2024-03-15T10:30:00Z';
  res.properties = {
    [Constants.HasDocumentFileValue]: [
      {
        type: Constants.DocumentFileValue,
        id: 'http://rdfh.ch/value/document-1',
        fileUrl: 'https://example.org/document.docx',
        filename: 'document.docx',
        userHasPermission: permission,
      } as unknown as ReadDocumentFileValue,
    ],
  };
  return generateDspResource(addDescriptionToResource(res, permission));
};

/**
 * Same resource, but its file value is withheld: `getFileValue()` returns `null` while the
 * resource stays viewable. The class still declares the `HasDocumentFileValue` cardinality,
 * which is what routes it to this wrapper rather than to the plain view (DEV-7072).
 */
const makeResourceWithheldFile = (): DspResource =>
  generateDspResource(withheldFileValue(makeResource().res, Constants.HasDocumentFileValue));

const meta: Meta<ResourceDocumentComponent> = {
  title: 'Resource Editor / Resource / Document',
  component: ResourceDocumentComponent,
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
          useValue: { getFileInfo: () => of({ originalFilename: 'document.docx' }), downloadProjectFile: () => {} },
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
      description: 'The document resource to display.',
      table: { type: { summary: 'DspResource' }, category: 'State' },
    },
  },
};
export default meta;
type Story = StoryObj<ResourceDocumentComponent>;

export const Editable: Story = {
  name: 'Shows document resource with header, legal info, representation and properties tab when user can edit (CR permission)',
  args: { resource: makeResource() },
  play: async ({ canvasElement, step }) => {
    await step('Resource header is rendered', async () => {
      await expect(canvasElement.querySelector('app-resource-header')).not.toBeNull();
    });
    await step('Document viewer is rendered', async () => {
      await expect(canvasElement.querySelector('app-document')).not.toBeNull();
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

export const WithheldFileValue: Story = {
  name: 'Shows the restricted notice instead of the viewer when the file value is withheld',
  args: { resource: makeResourceWithheldFile() },
  play: async ({ canvasElement, step }) => {
    await step('Restricted notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Viewer is not rendered', async () => {
      await expect(canvasElement.querySelector('app-document')).toBeNull();
    });
    await step('Legal panel is not rendered, so it never receives a null file value', async () => {
      await expect(canvasElement.querySelector('app-resource-legal')).toBeNull();
    });
  },
};

export const RestrictedResourceWithWithheldFile: Story = {
  name: 'Shows only the no-permission notice when the resource is restricted (RV) and none of its values is returned',
  args: {
    // What dsp-api returns to an anonymous user for a resource that grants them RV and its file nothing: the
    // resource with RV and no values at all.
    resource: (() => {
      const res = withheldFileValue(makeResource('RV').res, Constants.HasDocumentFileValue);
      res.userHasPermission = 'RV';
      res.properties = {};
      return generateDspResource(res);
    })(),
  },
  play: async ({ canvasElement, step }) => {
    await step('No-permission notice is rendered', async () => {
      await expect(canvasElement.querySelector('app-representation-restricted')).not.toBeNull();
    });
    await step('Restriction banner is not rendered: no value is restricted, so it has nothing to say', async () => {
      await expect(canvasElement.querySelector('app-resource-restriction app-alert-info')).toBeNull();
    });
  },
};
