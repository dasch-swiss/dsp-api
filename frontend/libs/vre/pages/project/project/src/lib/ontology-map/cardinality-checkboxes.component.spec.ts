import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { ProjectPageService } from '../project-page.service';
import { CardinalityCheckboxesComponent } from './cardinality-checkboxes.component';
import { CanDo, DATA_MODEL_EDITOR, DataModelEditor } from './data-model-editor';

describe('CardinalityCheckboxesComponent', () => {
  let fixture: ComponentFixture<CardinalityCheckboxesComponent>;
  let canSetCardinality: jest.Mock;
  let setCardinality: jest.Mock;
  const multiple = () =>
    fixture.nativeElement.querySelector('[data-cy="cardinality-multiple"] input') as HTMLInputElement;

  beforeEach(() => {
    canSetCardinality = jest.fn(() => of<CanDo>({ canDo: false, reason: 'Some resources have several values.' }));
    setCardinality = jest.fn(() => of(false));
    TestBed.configureTestingModule({
      imports: [CardinalityCheckboxesComponent],
      providers: [
        provideTranslateService(),
        { provide: DATA_MODEL_EDITOR, useValue: { canSetCardinality, setCardinality } as Partial<DataModelEditor> },
        { provide: ProjectPageService, useValue: { reloadProject: jest.fn() } },
      ],
    });
    fixture = TestBed.createComponent(CardinalityCheckboxesComponent);
    fixture.componentRef.setInput('cardinality', Cardinality._0_n);
    fixture.componentRef.setInput('classIri', 'Author');
    fixture.componentRef.setInput('propertyIri', 'hasOrcid');
    fixture.componentRef.setInput('changeable', true);
    fixture.detectChanges();
  });

  it('unticking "Multiple values" leaves the API check to the save dialog, which can say why not', () => {
    multiple().click();
    fixture.detectChanges();

    expect(setCardinality).toHaveBeenCalledWith('Author', 'hasOrcid', Cardinality._0_1);
  });

  it('ticks the box again when the change is not saved', () => {
    multiple().click();
    fixture.detectChanges();

    expect(multiple().checked).toBe(true);
    expect(multiple().disabled).toBe(false);
  });
});
