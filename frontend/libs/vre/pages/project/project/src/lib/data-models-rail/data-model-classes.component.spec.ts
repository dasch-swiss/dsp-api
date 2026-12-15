import { LiveAnnouncer } from '@angular/cdk/a11y';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject } from 'rxjs';
import { DATA_MODEL_EDITOR, DataModelEditor } from '../ontology-map/data-model-editor';
import { ClassRow } from '../ontology-map/ontology-graph-elements';
import { ProjectPageService } from '../project-page.service';
import { DataModelClassesComponent } from './data-model-classes.component';
import { DataModelsRailState } from './data-models-rail-state';

describe('DataModelClassesComponent, saving a new order', () => {
  let fixture: ComponentFixture<DataModelClassesComponent>;
  let component: DataModelClassesComponent;
  let save: Subject<boolean>;
  const classRows = signal<ClassRow[]>([]);
  const reloadProject = jest.fn();

  const overlay = () => fixture.nativeElement.querySelector('[data-cy="data-model-classes-saving"]');
  const inert = () => (fixture.nativeElement.querySelector('.section') as HTMLElement).hasAttribute('inert');
  const drop = () => {
    component.reorderProperties({ classIri: 'Book', propertyIris: ['b', 'a'] });
    fixture.detectChanges();
  };

  beforeEach(() => {
    jest.useFakeTimers();
    save = new Subject<boolean>();
    classRows.set([]);
    TestBed.configureTestingModule({
      imports: [DataModelClassesComponent],
      providers: [
        provideTranslateService(),
        { provide: LiveAnnouncer, useValue: { announce: jest.fn() } },
        { provide: ProjectPageService, useValue: { reloadProject } },
        { provide: DATA_MODEL_EDITOR, useValue: { reorderProperties: () => save } as Partial<DataModelEditor> },
        {
          provide: DataModelsRailState,
          useValue: { classRows, canEdit: signal(true), selected: signal(undefined), labelOf: (iri: string) => iri },
        },
      ],
    });
    // The page around the overlay, without the cards, which have tests of their own.
    TestBed.overrideTemplate(
      DataModelClassesComponent,
      `<div class="section" [attr.inert]="saving() ? '' : null"></div>
      @if (saving()) {
        <div data-cy="data-model-classes-saving"></div>
      }`
    );
    fixture = TestBed.createComponent(DataModelClassesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => jest.useRealTimers());

  it('covers the page and takes it from the keyboard until the data model is read again', () => {
    drop();
    expect(overlay()).toBeTruthy();
    expect(inert()).toBe(true);

    save.next(true);
    fixture.detectChanges();
    expect(reloadProject).toHaveBeenCalled();
    expect(overlay()).toBeTruthy();

    classRows.set([]);
    fixture.detectChanges();
    expect(overlay()).toBeNull();
    expect(inert()).toBe(false);
  });

  it('gives the page back when the order is not saved', () => {
    drop();
    save.next(false);
    fixture.detectChanges();
    expect(overlay()).toBeNull();
  });

  it('gives the page back when saving fails', () => {
    drop();
    save.error(new Error('offline'));
    fixture.detectChanges();
    expect(overlay()).toBeNull();
  });

  it('gives the page back when the data model is not read again in time', () => {
    drop();
    save.next(true);
    jest.advanceTimersByTime(15_000);
    fixture.detectChanges();
    expect(overlay()).toBeNull();
  });

  it('does not end on a reading that arrives before the order is saved', () => {
    drop();
    classRows.set([]);
    fixture.detectChanges();
    expect(overlay()).toBeTruthy();
  });
});

describe('DataModelClassesComponent, a project without a data model', () => {
  const render = (state: { loaded: boolean; noDataModel: boolean }) => {
    TestBed.configureTestingModule({
      imports: [DataModelClassesComponent],
      providers: [
        provideTranslateService(),
        { provide: LiveAnnouncer, useValue: { announce: jest.fn() } },
        { provide: ProjectPageService, useValue: { reloadProject: jest.fn() } },
        { provide: DATA_MODEL_EDITOR, useValue: {} as Partial<DataModelEditor> },
        {
          provide: DataModelsRailState,
          useValue: {
            classRows: signal<ClassRow[]>([]),
            canEdit: signal(true),
            loaded: signal(state.loaded),
            noDataModel: signal(state.noDataModel),
            graph: signal(undefined),
            descriptionsEnabled: signal(false),
            selected: signal(undefined),
            labelOf: (iri: string) => iri,
          },
        },
      ],
    });
    const fixture = TestBed.createComponent(DataModelClassesComponent);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    return {
      message: el.querySelector('[data-cy="data-model-classes-no-data-model"]'),
      create: el.querySelector('[data-cy="data-model-classes-create"]'),
      search: el.querySelector('[data-cy="data-model-classes-search"]'),
    };
  };

  it('says so and offers no class to create', () => {
    const { message, create, search } = render({ loaded: true, noDataModel: true });
    expect(message).toBeTruthy();
    expect(create).toBeNull();
    expect(search).toBeNull();
  });

  it('offers a class to create when there is one', () => {
    const { message, create } = render({ loaded: true, noDataModel: false });
    expect(message).toBeNull();
    expect(create).toBeTruthy();
  });

  it('says nothing yet while the data models are read, and keeps the search to focus', () => {
    const { message, search } = render({ loaded: false, noDataModel: false });
    expect(message).toBeNull();
    expect(search).toBeTruthy();
  });
});
