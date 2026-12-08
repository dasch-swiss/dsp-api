import { Cardinality, Constants } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { ProjectDataRightsService } from '@dasch-swiss/vre/shared/app-helper-services';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { of } from 'rxjs';
import { expect, userEvent, waitFor } from 'storybook/test';

import { CreateResourceFormComponent } from './create-resource-form.component';

const makeOntologyStub = (resourceClassIri: string) => ({
  classes: {
    [resourceClassIri]: {
      id: resourceClassIri,
      label: 'Thing',
      getResourcePropertiesList: () => [],
    },
  },
  properties: {},
});

const meta: Meta<CreateResourceFormComponent> = {
  title: 'Resource Creator / Create Resource Form',
  component: CreateResourceFormComponent,
  decorators: [
    applicationConfig({
      providers: [
        {
          provide: DspApiConnectionToken,
          useValue: {
            v2: {
              ontologyCache: {
                reloadCachedItem: () => of(null),
                getResourceClassDefinition: (iri: string) => of(makeOntologyStub(iri)),
              },
              res: {
                createResource: () => of({ id: 'http://rdfh.ch/resource/new' }),
              },
            },
          },
        },
        // The form loads the project's resource-side legal info on init; stub the rights service.
        { provide: ProjectDataRightsService, useValue: { forProject: () => of({ defaultDataAuthorship: [] }) } },
      ],
    }),
  ],
  argTypes: {
    resourceClassIri: {
      description: 'IRI of the resource class to create an instance of.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
    projectIri: {
      description: 'IRI of the project the resource will belong to.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
    projectShortcode: {
      description: 'Shortcode of the project.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
    descriptionsEnabled: {
      description: 'Whether the project offers resource descriptions, which adds a collapsed description field.',
      table: { type: { summary: 'boolean' }, category: 'State' },
    },
    createdResourceIri: {
      description: 'Emitted with the IRI of the newly created resource.',
      table: { type: { summary: 'EventEmitter<string>' }, category: 'Outputs' },
    },
    cancelled: {
      description: 'Emitted when the user cancels the form.',
      table: { type: { summary: 'EventEmitter<void>' }, category: 'Outputs' },
    },
  },
};
export default meta;
type Story = StoryObj<CreateResourceFormComponent>;

export const DefaultView: Story = {
  name: 'Shows label input, cancel and submit buttons',
  args: {
    resourceClassIri: 'http://example.org/onto#Thing',
    projectIri: 'http://rdfh.ch/projects/test',
    projectShortcode: 'test',
  },
  play: async ({ canvasElement, step }) => {
    await step('Label input is rendered', async () => {
      const labelInput = canvasElement.querySelector('[data-cy="label-input"]');
      await expect(labelInput).not.toBeNull();
    });
    await step('Cancel button is rendered', async () => {
      const cancelButton = canvasElement.querySelector('[data-cy="cancel-button"]');
      await expect(cancelButton).not.toBeNull();
    });
    await step('Submit button is rendered', async () => {
      const submitButton = canvasElement.querySelector('[data-cy="submit-button"]');
      await expect(submitButton).not.toBeNull();
    });
  },
};

const makeDescriptionOntologyStub = (resourceClassIri: string) => ({
  classes: {
    [resourceClassIri]: {
      id: resourceClassIri,
      label: 'Thing',
      getResourcePropertiesList: () => [
        {
          propertyIndex: Constants.HasDescription,
          cardinality: Cardinality._0_1,
          propertyDefinition: {
            id: Constants.HasDescription,
            objectType: Constants.TextValue,
            guiElement: Constants.GuiRichText,
            subPropertyOf: [],
            labels: [{ language: 'en', value: 'Description' }],
            comments: [],
          },
        },
      ],
    },
  },
  properties: {},
});

export const DescriptionCollapsedAndExpanded: Story = {
  name: 'Offers the description collapsed in a project that switched it on',
  args: { ...DefaultView.args, descriptionsEnabled: true },
  decorators: [
    applicationConfig({
      providers: [
        {
          provide: DspApiConnectionToken,
          useValue: {
            v2: {
              ontologyCache: {
                reloadCachedItem: () => of(null),
                getResourceClassDefinition: (iri: string) => of(makeDescriptionOntologyStub(iri)),
              },
              res: { createResource: () => of({ id: 'http://rdfh.ch/resource/new' }) },
            },
          },
        },
      ],
    }),
  ],
  play: async ({ canvasElement, step }) => {
    const addButton = () => canvasElement.querySelector<HTMLButtonElement>('[data-cy="add-collapsible-value"]');

    await step('The description is collapsed to an add button', async () => {
      await waitFor(() => expect(addButton()).not.toBeNull());
    });
    await step('Adding opens the editor and leaves no add button', async () => {
      await userEvent.click(addButton()!);
      await waitFor(() => expect(addButton()).toBeNull());
      await waitFor(() => expect(canvasElement.querySelector('app-ck-editor')).not.toBeNull());
    });
  },
};
