import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideTranslateService } from '@ngx-translate/core';
import { DATA_MODEL_EDITOR, DataModelEditor } from '../ontology-map/data-model-editor';
import { ProjectPageService } from '../project-page.service';
import { DataModelPropertiesComponent } from './data-model-properties.component';
import { DataModelsRailState } from './data-models-rail-state';

describe('DataModelPropertiesComponent, a project without a data model', () => {
  // jsdom has no ResizeObserver; the table's box observes its width.
  beforeAll(() => {
    globalThis.ResizeObserver = class {
      observe = jest.fn();
      unobserve = jest.fn();
      disconnect = jest.fn();
    } as unknown as typeof ResizeObserver;
  });
  afterAll(() => delete (globalThis as { ResizeObserver?: unknown }).ResizeObserver);

  const render = (noDataModel: boolean) => {
    TestBed.configureTestingModule({
      imports: [DataModelPropertiesComponent],
      providers: [
        provideTranslateService(),
        provideNoopAnimations(),
        { provide: ProjectPageService, useValue: { reloadProject: jest.fn() } },
        { provide: DATA_MODEL_EDITOR, useValue: {} as Partial<DataModelEditor> },
        {
          provide: DataModelsRailState,
          useValue: {
            propertyRows: signal([]),
            canEdit: signal(true),
            loaded: signal(true),
            noDataModel: signal(noDataModel),
            graph: signal(undefined),
            selected: signal(undefined),
            labelOf: (iri: string) => iri,
          },
        },
      ],
    });
    const fixture = TestBed.createComponent(DataModelPropertiesComponent);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    return {
      message: el.querySelector('[data-cy="data-model-properties-no-data-model"]'),
      create: el.querySelector('[data-cy="data-model-properties-create"]'),
    };
  };

  it('says so and offers no property to create', () => {
    const { message, create } = render(true);
    expect(message).toBeTruthy();
    expect(create).toBeNull();
  });

  it('offers a property to create when there is one', () => {
    const { message, create } = render(false);
    expect(message).toBeNull();
    expect(create).toBeTruthy();
  });
});
