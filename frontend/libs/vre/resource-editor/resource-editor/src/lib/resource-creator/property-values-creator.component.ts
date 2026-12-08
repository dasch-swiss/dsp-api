import {
  afterNextRender,
  ChangeDetectorRef,
  Component,
  ElementRef,
  inject,
  Injector,
  Input,
  TemplateRef,
  ViewChild,
} from '@angular/core';
import { AbstractControl, FormBuilder } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { TranslatePipe } from '@ngx-translate/core';
import { FormValueArray } from '../properties/properties-display/property-value/form-value-array.type';
import { propertiesTypeMapping } from '../properties/properties-display/property-value/resource-payloads-mapping';
import { TemplateEditorSwitcherComponent } from '../properties/properties-display/template-switcher/template-editor-switcher.component';
import { PropertyValueCreatorComponent } from './property-value-creator.component';

@Component({
  selector: 'app-property-values-creator',
  template: `
    <app-template-editor-switcher
      [myPropertyDefinition]="myProperty.propDef"
      [resourceClassIri]="resourceClassIri"
      [projectIri]="projectIri"
      [projectShortcode]="projectShortcode"
      [descriptionsEnabled]="descriptionsEnabled"
      (templateFound)="templateFound($event)" />

    @for (control of formArray.controls; track control; let index = $index) {
      <app-property-value-creator
        [myProperty]="myProperty"
        [formGroup]="control"
        [template]="template"
        [canRemoveValue]="canRemoveValue"
        [autofocus]="control === autofocusControl"
        (removeValue)="removeValue(index)" />
    }

    @if (collapsible) {
      @if (formArray.length === 0) {
        <button mat-button type="button" #addButton data-cy="add-collapsible-value" (click)="addCollapsedEntry()">
          <mat-icon>add</mat-icon>
          {{ 'resourceEditor.resourceCreator.propertyValuesCreator.addDescription' | translate }}
        </button>
      }
    } @else if (
      (myProperty.guiDef.cardinality === Cardinality._0_n || myProperty.guiDef.cardinality === Cardinality._1_n) &&
      formArray.controls[formArray.controls.length - 1].value.item !== null
    ) {
      <button
        mat-icon-button
        type="button"
        (click)="addEntry()"
        [matTooltip]="'resourceEditor.resourceCreator.propertyValuesCreator.addNewValue' | translate">
        <mat-icon>add_circle</mat-icon>
      </button>
    }
  `,
  imports: [
    TemplateEditorSwitcherComponent,
    PropertyValueCreatorComponent,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    TranslatePipe,
  ],
})
export class PropertyValuesCreatorComponent {
  @Input({ required: true }) myProperty!: PropertyInfoValues;
  @Input({ required: true }) formArray!: FormValueArray;
  @Input({ required: true }) resourceClassIri!: string;
  @Input({ required: true }) projectIri!: string;
  @Input({ required: true }) projectShortcode!: string;
  @Input() descriptionsEnabled = false;
  /**
   * The property holds at most one optional value: it starts as an add button, which opens the value, and removing the
   * value collapses it back.
   */
  @Input() collapsible = false;

  @ViewChild('addButton', { read: ElementRef }) addButton?: ElementRef<HTMLButtonElement>;

  template!: TemplateRef<any>;
  Cardinality = Cardinality;

  private readonly _host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly _injector = inject(Injector);

  /** The value that asks its editor for focus, set when the user adds it rather than when the form builds it. */
  protected autofocusControl?: AbstractControl;

  constructor(
    private readonly _cd: ChangeDetectorRef,
    private readonly _fb: FormBuilder
  ) {}

  templateFound(template: TemplateRef<any>) {
    this.template = template;
    this._cd.detectChanges();
  }

  protected get canRemoveValue(): boolean {
    return this.collapsible || (this._allowsSeveralValues && this.formArray.length > 1);
  }

  addEntry() {
    this._pushEntry();
  }

  addCollapsedEntry() {
    const entry = this._pushEntry();
    this.autofocusControl = entry;
    // A plain input or textarea exists once the row has rendered; a rich text editor focuses itself when ready.
    afterNextRender(
      () => {
        const rows = this._host.nativeElement.querySelectorAll<HTMLElement>('[data-cy="value-editor"]');
        rows[rows.length - 1]?.querySelector<HTMLElement>('input:not([type="hidden"]), textarea')?.focus();
      },
      { injector: this._injector }
    );
  }

  private get _allowsSeveralValues(): boolean {
    return [Cardinality._0_n, Cardinality._1_n].includes(this.myProperty.guiDef.cardinality);
  }

  private _pushEntry(): AbstractControl {
    const propertyType = propertiesTypeMapping.get(this.myProperty.propDef.objectType!)!;

    const formGroup = this._fb.group({
      item: propertyType.control(propertyType.newValue) as AbstractControl,
      comment: this._fb.control<string | null>(null),
    });

    this.formArray.push(formGroup);
    return formGroup;
  }

  removeValue(index: number) {
    this.formArray.removeAt(index);
    if (this.collapsible && this.formArray.length === 0) {
      afterNextRender(() => this.addButton?.nativeElement.focus(), { injector: this._injector });
    }
  }
}
