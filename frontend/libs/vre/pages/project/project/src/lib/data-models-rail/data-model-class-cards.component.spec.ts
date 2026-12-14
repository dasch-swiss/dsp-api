import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatTooltip } from '@angular/material/tooltip';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { provideTranslateService } from '@ngx-translate/core';
import { ClassRow } from '../ontology-map/ontology-graph-elements';
import { ProjectPageService } from '../project-page.service';
import { DataModelClassCardsComponent } from './data-model-class-cards.component';
import { DataModelsRailState } from './data-models-rail-state';

const row = (id: string, label: string, description: string): ClassRow => ({
  id: `http://0.0.0.0:3333/ontology/0001/anything/v2#${id}`,
  label,
  name: id,
  description,
  descriptions: [],
  labels: [],
  properties: 0,
  propertyList: [],
  linksTo: [],
  linkedFrom: [],
  depth: 0,
});

describe('DataModelClassCardsComponent', () => {
  let fixture: ComponentFixture<DataModelClassCardsComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DataModelClassCardsComponent],
      providers: [
        provideTranslateService(),
        provideRouter([]),
        { provide: DataModelsRailState, useValue: {} },
        { provide: ProjectPageService, useValue: { reloadProject: jest.fn() } },
        { provide: NotificationService, useValue: { openSnackBar: jest.fn() } },
      ],
    });
    fixture = TestBed.createComponent(DataModelClassCardsComponent);
    fixture.componentRef.setInput('rows', [
      row('EditedText', '[AWG] Edited musical text', 'A musical text prepared according to the guidelines.'),
      row('Thing', 'Thing', ''),
    ]);
    fixture.componentRef.setInput('labelOf', (iri: string) => iri);
    fixture.detectChanges();
  });

  it("shows a class's description when its title is hovered, and nothing for a class without one", () => {
    const tooltips = fixture.debugElement
      .queryAll(By.css('[data-cy="data-model-class-card-title"]'))
      .map(title => title.injector.get(MatTooltip));

    expect(tooltips.map(tooltip => tooltip.message)).toEqual([
      'A musical text prepared according to the guidelines.',
      '',
    ]);
    expect(tooltips[0].position).toBe('above');
  });
});
