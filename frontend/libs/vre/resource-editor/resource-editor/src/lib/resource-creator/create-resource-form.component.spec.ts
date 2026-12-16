import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, fakeAsync, flush, TestBed } from '@angular/core/testing';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { Cardinality, Constants, KnoraApiConnection, ReadResource } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { ProjectDataRights, ProjectDataRightsService } from '@dasch-swiss/vre/shared/app-helper-services';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { config, of, Subject } from 'rxjs';
import { TemplateEditorSwitcherComponent } from '../properties/properties-display/template-switcher/template-editor-switcher.component';
import { FileForm } from '../representation/file-form.type';
import { CreateResourceFormFileComponent } from './create-resource-form-file.component';
import { CreateResourceFormComponent } from './create-resource-form.component';

describe('CreateResourceFormComponent', () => {
  let component: CreateResourceFormComponent;
  let fixture: ComponentFixture<CreateResourceFormComponent>;
  let mockDspApiConnection: jest.Mocked<KnoraApiConnection>;

  beforeEach(async () => {
    mockDspApiConnection = {
      v2: {
        ontologyCache: {
          reloadCachedItem: jest.fn().mockReturnValue(of({})),
          getResourceClassDefinition: jest.fn().mockReturnValue(
            of({
              classes: {
                'http://test.org/TestClass': {
                  id: 'http://test.org/TestClass',
                  getResourcePropertiesList: jest.fn().mockReturnValue([]),
                },
              },
              properties: {},
            })
          ),
        },
        res: {
          createResource: jest.fn().mockReturnValue(of({ id: 'http://test.org/resource/123' })),
        },
      },
    } as any;

    await TestBed.configureTestingModule({
      imports: [CreateResourceFormComponent, ReactiveFormsModule],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        FormBuilder,
        { provide: DspApiConnectionToken, useValue: mockDspApiConnection },
        // The form loads the project's resource-side legal info on init; stub the rights service.
        {
          provide: ProjectDataRightsService,
          useValue: { forProject: jest.fn().mockReturnValue(of({ defaultDataAuthorship: [] })) },
        },
        provideTranslateService(),
        TranslateService,
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateResourceFormComponent);
    component = fixture.componentInstance;
    component.resourceClassIri = 'http://test.org/TestClass';
    component.projectIri = 'http://test.org/project/123';
    component.projectShortcode = 'test';
  });

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('Cancel button interaction', () => {
    beforeEach(() => {
      fixture.detectChanges();
    });

    it('should emit cancelled event when cancel button is clicked', () => {
      const cancelledSpy = jest.fn();
      component.cancelled.subscribe(cancelledSpy);
      const cancelButton = fixture.nativeElement.querySelector('[data-cy="cancel-button"]');

      cancelButton.click();

      expect(cancelledSpy).toHaveBeenCalledTimes(1);
    });

    it('should prevent form submission with type="button"', () => {
      const cancelButton = fixture.nativeElement.querySelector('[data-cy="cancel-button"]');

      expect(cancelButton.getAttribute('type')).toBe('button');
    });
  });

  describe('submitData', () => {
    it('should not submit if form is invalid', () => {
      component.ngOnInit();
      fixture.detectChanges();

      component.form.controls.label.setValue('');
      component.submitData();

      expect(mockDspApiConnection.v2.res.createResource).not.toHaveBeenCalled();
    });
  });

  describe('resource-side legal info', () => {
    const PLACEHOLDER = 'urn:dasch:placeholder';

    /** Re-stub the rights service before init, since `ngOnInit` is what reads it. */
    const givenProjectRights = (rights: Partial<ProjectDataRights>) => {
      const service = TestBed.inject(ProjectDataRightsService);
      (service.forProject as jest.Mock).mockReturnValue(
        of({
          defaultDataAuthorship: [],
          isPlaceholderLicense: false,
          isPlaceholderCopyrightHolder: false,
          ...rights,
        })
      );
      component.ngOnInit();
    };

    it('should seed the authorship field with the project default', () => {
      givenProjectRights({ defaultDataAuthorship: ['Ada Lovelace'] });

      expect(component.form.controls.resourceAuthorship.value).toEqual(['Ada Lovelace']);
    });

    it('should flag a placeholder license and drop its dead url', () => {
      givenProjectRights({ isPlaceholderLicense: true });

      expect(component.isPlaceholderLicense).toBe(true);
      expect(component.dataLicenseUrl).toBeUndefined();
    });

    it('should flag a placeholder copyright holder rather than showing the raw sentinel', () => {
      givenProjectRights({ copyrightHolder: PLACEHOLDER, isPlaceholderCopyrightHolder: true });

      expect(component.isPlaceholderCopyrightHolder).toBe(true);
    });

    it('should never render the raw sentinel in the locked legal rows', () => {
      givenProjectRights({
        copyrightHolder: PLACEHOLDER,
        isPlaceholderCopyrightHolder: true,
        isPlaceholderLicense: true,
      });
      fixture.detectChanges();

      expect(fixture.nativeElement.textContent).not.toContain(PLACEHOLDER);
      expect(fixture.nativeElement.innerHTML).not.toContain(PLACEHOLDER);
    });
  });
});

describe('CreateResourceFormComponent when the create fails', () => {
  const CLASS_IRI = 'http://test.org/TestClass';
  let fixture: ComponentFixture<CreateResourceFormComponent>;
  let component: CreateResourceFormComponent;
  let response: Subject<ReadResource>;
  let createResource: jest.Mock;
  const previousOnUnhandledError = config.onUnhandledError;

  const fileForm = (): FileForm =>
    fixture.debugElement.query(By.directive(CreateResourceFormFileComponent)).componentInstance.form;
  const submitButton = (): HTMLButtonElement => fixture.nativeElement.querySelector('[data-cy="submit-button"]');

  beforeEach(async () => {
    response = new Subject();
    createResource = jest.fn(() => response);
    // The failed create reaches the global error handler as an unhandled error; keep it out of the test run.
    config.onUnhandledError = jest.fn();

    await TestBed.configureTestingModule({
      imports: [CreateResourceFormComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        {
          provide: DspApiConnectionToken,
          useValue: {
            v2: {
              ontologyCache: {
                reloadCachedItem: jest.fn().mockReturnValue(of({})),
                getResourceClassDefinition: jest.fn().mockReturnValue(
                  of({
                    classes: { [CLASS_IRI]: { id: CLASS_IRI, getResourcePropertiesList: () => [] } },
                    properties: { [Constants.HasStillImageFileValue]: {} },
                  })
                ),
              },
              res: { createResource },
            },
          },
        },
        {
          provide: ProjectDataRightsService,
          useValue: { forProject: jest.fn().mockReturnValue(of({ defaultDataAuthorship: [] })) },
        },
        provideTranslateService(),
      ],
    })
      .overrideComponent(CreateResourceFormFileComponent, { set: { template: '', imports: [] } })
      .compileComponents();

    fixture = TestBed.createComponent(CreateResourceFormComponent);
    component = fixture.componentInstance;
    component.resourceClassIri = CLASS_IRI;
    component.projectIri = 'http://test.org/project/123';
    component.projectShortcode = 'test';
    fixture.detectChanges();
  });

  afterEach(() => {
    config.onUnhandledError = previousOnUnhandledError;
  });

  it('keeps the form rendered with its values, bound to the file control the parent holds', fakeAsync(() => {
    const form = fixture.nativeElement.querySelector('form');
    component.form.controls.label.setValue('My label');
    fileForm().controls.link.setValue('image.jp2');

    submitButton().click();
    fixture.detectChanges();
    expect(createResource).toHaveBeenCalledTimes(1);
    expect(submitButton().getAttribute('aria-disabled')).toBe('true');

    response.error(new Error('503'));
    flush();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('form')).toBe(form);
    expect(component.form.controls.label.value).toBe('My label');
    expect(component.form.controls.file).toBe(fileForm());
    expect(component.form.controls.file!.controls.link.value).toBe('image.jp2');
    expect(submitButton().getAttribute('aria-disabled')).toBeNull();
  }));

  it('sends no second request when submit is clicked again while the create runs', () => {
    component.form.controls.label.setValue('My label');
    fileForm().controls.link.setValue('image.jp2');

    submitButton().click();
    submitButton().click();

    expect(createResource).toHaveBeenCalledTimes(1);
  });
});

describe('CreateResourceFormComponent description', () => {
  const CLASS_IRI = 'http://test.org/TestClass';
  const OWN_IRI = 'http://test.org/ownText';
  let fixture: ComponentFixture<CreateResourceFormComponent>;
  let component: CreateResourceFormComponent;
  let createResource: jest.Mock;

  const guiProperty = (id: string, subPropertyOf: string[] = [], cardinality = Cardinality._0_1) => ({
    propertyIndex: id,
    cardinality,
    propertyDefinition: {
      id,
      objectType: Constants.TextValue,
      guiElement: Constants.GuiRichText,
      subPropertyOf,
      labels: [],
      comments: [],
    },
  });

  const setup = async (descriptionsEnabled: boolean, extraProperties: ReturnType<typeof guiProperty>[] = []) => {
    createResource = jest.fn().mockReturnValue(of({ id: 'http://test.org/resource/1' }));
    await TestBed.configureTestingModule({
      imports: [CreateResourceFormComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        {
          provide: DspApiConnectionToken,
          useValue: {
            v2: {
              ontologyCache: {
                reloadCachedItem: jest.fn().mockReturnValue(of({})),
                getResourceClassDefinition: jest.fn().mockReturnValue(
                  of({
                    classes: {
                      [CLASS_IRI]: {
                        id: CLASS_IRI,
                        getResourcePropertiesList: () => [
                          guiProperty(OWN_IRI),
                          guiProperty(Constants.HasDescription, [], Cardinality._0_n),
                          ...extraProperties,
                        ],
                      },
                    },
                    properties: {},
                  })
                ),
              },
              res: { createResource },
            },
          },
        },
        {
          provide: ProjectDataRightsService,
          useValue: { forProject: jest.fn().mockReturnValue(of({ defaultDataAuthorship: [] })) },
        },
        provideTranslateService(),
      ],
    })
      .overrideComponent(TemplateEditorSwitcherComponent, { set: { template: '', imports: [] } })
      .compileComponents();

    fixture = TestBed.createComponent(CreateResourceFormComponent);
    component = fixture.componentInstance;
    component.resourceClassIri = CLASS_IRI;
    component.projectIri = 'http://test.org/project/123';
    component.projectShortcode = 'test';
    component.descriptionsEnabled = descriptionsEnabled;
    fixture.detectChanges();
  };

  const propertyIris = () => component.properties.map(p => p.propDef.id);
  const descriptionRow = (): HTMLElement =>
    fixture.nativeElement.querySelector(`[data-cy="creator-row-${Constants.HasDescription}"]`);
  const addButton = (): HTMLButtonElement | null => descriptionRow().querySelector('[data-cy="add-value"]');
  const descriptionArray = () => component.form.controls.properties.controls[Constants.HasDescription];

  it('offers the description first, with one empty value open, when the project switched it on', async () => {
    await setup(true);

    expect(propertyIris()).toEqual([Constants.HasDescription, OWN_IRI]);
    expect(descriptionArray().length).toBe(1);
    expect(descriptionArray().valid).toBe(true);
  });

  it('adds another description once the open one has a value', async () => {
    await setup(true);
    expect(addButton()).toBeNull();

    descriptionArray().at(0).controls.item.setValue('<p>One</p>');
    fixture.detectChanges();
    addButton()!.click();
    fixture.detectChanges();

    expect(descriptionArray().length).toBe(2);
  });

  it('has no description when the project has it switched off', async () => {
    await setup(false);

    expect(propertyIris()).toEqual([OWN_IRI]);
  });

  it('has no description when the class has its own subproperty of it', async () => {
    await setup(true, [guiProperty('http://test.org/ownDescription', [Constants.HasDescription])]);

    expect(propertyIris()).not.toContain(Constants.HasDescription);
  });

  it('posts only the descriptions that have a value', async () => {
    await setup(true);
    component.form.controls.label.setValue('A label');

    component.submitData();
    expect(Object.keys(createResource.mock.calls[0][0].properties)).not.toContain(Constants.HasDescription);

    descriptionArray().at(0).controls.item.setValue('   ');
    component.submitData();
    expect(Object.keys(createResource.mock.calls[1][0].properties)).not.toContain(Constants.HasDescription);

    descriptionArray().at(0).controls.item.setValue('<p>About</p>');
    fixture.detectChanges();
    addButton()!.click();
    descriptionArray().at(1).controls.item.setValue('  ');
    component.submitData();
    expect(createResource.mock.calls[2][0].properties[Constants.HasDescription]).toHaveLength(1);
  });
});
