import { Component, TemplateRef, ViewChild } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormBuilder } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { Cardinality, Constants } from '@dasch-swiss/dsp-js';
import { PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { provideTranslateService } from '@ngx-translate/core';
import { FormValueArray } from '../properties/properties-display/property-value/form-value-array.type';
import { TemplateEditorSwitcherComponent } from '../properties/properties-display/template-switcher/template-editor-switcher.component';
import { PropertyValuesCreatorComponent } from './property-values-creator.component';

@Component({
  imports: [PropertyValuesCreatorComponent],
  template: `
    <ng-template #editor let-item="item" let-autofocus="autofocus">
      <input data-probe="native" />
      <span data-probe="rich" [attr.data-autofocus]="autofocus"></span>
    </ng-template>
    <app-property-values-creator
      [myProperty]="property"
      [formArray]="formArray"
      [collapsible]="true"
      resourceClassIri="http://example.org#Thing"
      projectIri="http://rdfh.ch/projects/0001"
      projectShortcode="0001" />
  `,
})
class HostComponent {
  @ViewChild('editor', { static: true }) editor!: TemplateRef<unknown>;
  @ViewChild(PropertyValuesCreatorComponent, { static: true }) creator!: PropertyValuesCreatorComponent;
  property = {
    propDef: { id: Constants.HasDescription, objectType: Constants.TextValue, subPropertyOf: [] },
    guiDef: { cardinality: Cardinality._0_1 },
    values: [],
  } as unknown as PropertyInfoValues;
  formArray = new FormBuilder().array([]) as unknown as FormValueArray;
}

describe('PropertyValuesCreatorComponent (collapsible)', () => {
  let fixture: ComponentFixture<HostComponent>;

  const addButton = (): HTMLButtonElement | null =>
    fixture.nativeElement.querySelector('[data-cy="add-collapsible-value"]');
  const probe = (kind: string): HTMLElement => fixture.nativeElement.querySelector(`[data-probe="${kind}"]`);

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [HostComponent], providers: [provideTranslateService()] })
      .overrideComponent(TemplateEditorSwitcherComponent, { set: { template: '', imports: [] } })
      .compileComponents();
    fixture = TestBed.createComponent(HostComponent);
    document.body.appendChild(fixture.nativeElement);
    fixture.autoDetectChanges(true);
    fixture.componentInstance.creator.templateFound(fixture.componentInstance.editor);
    await fixture.whenStable();
  });

  afterEach(() => fixture.nativeElement.remove());

  it('asks the added editor to focus itself', () => {
    expect(fixture.debugElement.query(By.css('[data-probe]'))).toBeNull();

    addButton()!.click();
    fixture.detectChanges();

    expect(probe('rich').getAttribute('data-autofocus')).toBe('true');
  });

  it('focuses a plain input of the added value', async () => {
    addButton()!.click();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(document.activeElement).toBe(probe('native'));
  });

  it('puts focus back on the add button when the only value is removed', async () => {
    addButton()!.click();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('button[color="primary"]').click();
    await fixture.whenStable();

    expect(document.activeElement).toBe(addButton());
  });
});
