import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { ProjectPageService } from '../project-page.service';
import { CardinalityCheckboxesComponent } from './cardinality-checkboxes.component';
import { DATA_MODEL_EDITOR, DataModelEditor } from './data-model-editor';

describe('CardinalityCheckboxesComponent', () => {
  let fixture: ComponentFixture<CardinalityCheckboxesComponent>;
  let setCardinality: jest.Mock;
  const multiple = () =>
    fixture.nativeElement.querySelector('[data-cy="cardinality-multiple"] input') as HTMLInputElement;

  beforeEach(() => {
    setCardinality = jest.fn(() => of(false));
    TestBed.configureTestingModule({
      imports: [CardinalityCheckboxesComponent],
      providers: [
        provideTranslateService(),
        { provide: DATA_MODEL_EDITOR, useValue: { setCardinality } as Partial<DataModelEditor> },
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

  it('asks the API nothing on hover: both boxes stay clickable, the dialog asks once one is clicked', () => {
    jest.useFakeTimers();
    fixture.nativeElement.dispatchEvent(new MouseEvent('mouseenter'));
    jest.advanceTimersByTime(1000);
    fixture.detectChanges();
    jest.useRealTimers();

    const required = fixture.nativeElement.querySelector('[data-cy="cardinality-required"] input') as HTMLInputElement;
    expect(multiple().disabled).toBe(false);
    expect(required.disabled).toBe(false);
    expect(setCardinality).not.toHaveBeenCalled();
  });
});
