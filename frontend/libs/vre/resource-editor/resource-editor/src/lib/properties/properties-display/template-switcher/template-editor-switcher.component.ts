import { CdkTextareaAutosize } from '@angular/cdk/text-field';
import { AfterViewInit, Component, EventEmitter, Input, Output, TemplateRef, ViewChild } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { MatError, MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import {
  Constants,
  PropertyDefinition,
  ReadTextValueAsHtml,
  ReadTextValueAsString,
  ReadTextValueAsXml,
  ReadValue,
} from '@dasch-swiss/dsp-js';
import { DateValueComponent } from '@dasch-swiss/vre/ui/date-picker';
import { CkEditorComponent, CommonInputComponent, HumanReadableErrorPipe } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';
import { JsLibPotentialError } from '../property-value/JsLibPotentialError';
import { provideCompactFormFieldOptions } from './compact-form-field-options';
import { BooleanValueComponent } from './value-components/boolean-value.component';
import { ColorValueComponent } from './value-components/color-value.component';
import { GeolocationValueComponent } from './value-components/geolocation-value.component';
import { GeonameValueComponent } from './value-components/geoname-value.component';
import { IntervalValueComponent } from './value-components/interval-value.component';
import { LinkValueComponent } from './value-components/link-value.component';
import { ListValueComponent } from './value-components/list-value.component';
import { TimeValueComponent } from './value-components/time-value.component';

@Component({
  selector: 'app-template-editor-switcher',
  imports: [
    CdkTextareaAutosize,
    MatFormField,
    MatInput,
    ReactiveFormsModule,
    TranslatePipe,
    MatError,
    HumanReadableErrorPipe,
    BooleanValueComponent,
    ListValueComponent,
    ColorValueComponent,
    CkEditorComponent,
    CommonInputComponent,
    DateValueComponent,
    TimeValueComponent,
    IntervalValueComponent,
    GeolocationValueComponent,
    GeonameValueComponent,
    LinkValueComponent,
  ],
  // Reaches the editors wherever these templates are stamped: an embedded view injects from where it
  // was declared.
  providers: [provideCompactFormFieldOptions()],
  template: `
    <ng-template #intEditorTpl let-item="item">
      <mat-form-field style="width: 100%">
        <input
          matInput
          [formControl]="item"
          type="number"
          data-cy="int-input"
          [placeholder]="('resourceEditor.templateSwitcher.example' | translate) + ' 42'" />
        @if (item.errors; as errors) {
          <mat-error>
            {{ errors | humanReadableError }}
          </mat-error>
        }
      </mat-form-field>
    </ng-template>

    <ng-template #decimalEditorTpl let-item="item">
      <mat-form-field style="width: 100%">
        <input
          matInput
          [formControl]="item"
          type="number"
          step="0.05"
          [placeholder]="('resourceEditor.templateSwitcher.example' | translate) + ' 3.14'" />
      </mat-form-field>
      @if (item.touched && item.errors; as errors) {
        <mat-error>
          {{ errors | humanReadableError }}
        </mat-error>
      }
    </ng-template>

    <ng-template #booleanEditorTpl let-item="item">
      <app-boolean-value [control]="item" />
    </ng-template>

    <ng-template #listEditorTpl let-item="item">
      <app-list-value [control]="item" [propertyDef]="propertyDefinition" />
    </ng-template>

    <ng-template #colorEditorTpl let-control="item">
      <app-color-value [control]="control" />
    </ng-template>

    <ng-template #richTextEditorTpl let-item="item" let-autofocus="autofocus">
      <app-ck-editor [control]="item" [projectShortcode]="projectShortcode" [autofocus]="autofocus ?? false" />
    </ng-template>

    <ng-template #textEditorTpl let-item="item">
      <app-common-input
        [control]="item"
        [withLabel]="false"
        style="width: 100%"
        data-cy="text-input"
        [label]="('resourceEditor.templateSwitcher.example' | translate) + ' Lorem ipsum ...'" />
    </ng-template>

    <ng-template #textHtmlEditorTpl>This value cannot be edited.</ng-template>

    <ng-template #paragraphEditorTpl let-item="item">
      <mat-form-field style="width: 100%">
        <!-- Three lines to start, growing with the text up to twelve: nine fixed rows made an
             empty paragraph the tallest thing in a table row (DEV-7611). -->
        <textarea
          matInput
          cdkTextareaAutosize
          cdkAutosizeMinRows="3"
          cdkAutosizeMaxRows="12"
          [formControl]="item"
          [placeholder]="('resourceEditor.templateSwitcher.example' | translate) + ' Lorem ipsum ...'"></textarea>
      </mat-form-field>
      @if (item.touched && item.errors; as errors) {
        <mat-error>
          {{ errors | humanReadableError }}
        </mat-error>
      }
    </ng-template>

    <!-- No mat-error here: app-date-value reports its own failures, and it can say which one it
    is — "One date is required", "End date is required", "End date must be after start date" —
    where the generic pipe only ever says "This field is required". Rendering both showed the same
    problem twice, the second time less accurately. -->
    <ng-template #dateEditorTpl let-control="item">
      <app-date-value [formControl]="control" />
    </ng-template>

    <ng-template #timeEditorTpl let-item="item">
      <app-time-value [control]="item" />
    </ng-template>

    <ng-template #intervalEditorTpl let-item="item">
      <app-interval-value [control]="item" />
    </ng-template>

    <ng-template #geoNameEditorTpl let-item="item">
      <app-geoname-value [control]="item" />
    </ng-template>

    <ng-template #geolocationEditorTpl let-item="item">
      <app-geolocation-value [control]="item" />
    </ng-template>

    <ng-template #linkEditorTpl let-item="item">
      <app-link-value
        [control]="item"
        [defaultValue]="value"
        [propIri]="myPropertyDefinition.id"
        [resourceClassIri]="resourceClassIri"
        [projectIri]="projectIri"
        [projectShortcode]="projectShortcode!"
        [descriptionsEnabled]="descriptionsEnabled" />
    </ng-template>

    <ng-template #uriEditorTpl let-item="item">
      <app-common-input
        [control]="item"
        [withLabel]="false"
        [label]="('resourceEditor.templateSwitcher.example' | translate) + ' https://en.wikipedia.org'"
        [validatorErrors]="[{ errorKey: 'pattern', message: 'This is not a valid link.' }]" />
    </ng-template>

    <ng-template #regionPreviewEditorTpl let-item="item">
      <app-common-input
        [control]="item"
        [withLabel]="false"
        [label]="'resourceEditor.annotationPreview.iriInputLabel' | translate"
        [validatorErrors]="[
          { errorKey: 'pattern', message: 'resourceEditor.annotationPreview.notAValidIri' | translate },
        ]" />
    </ng-template>
  `,
})
export class TemplateEditorSwitcherComponent implements AfterViewInit {
  @Input({ required: true }) myPropertyDefinition!: PropertyDefinition;
  @Input({ required: true }) resourceClassIri!: string;
  @Input({ required: true }) projectIri!: string;
  @Input({ required: true }) projectShortcode!: string;
  /** Whether the project offers resource descriptions, for a resource created from a link editor. */
  @Input() descriptionsEnabled = false;
  @Input() value?: ReadValue;
  @Output() templateFound = new EventEmitter<TemplateRef<any>>();

  @ViewChild('intEditorTpl') intEditorTpl!: TemplateRef<any>;
  @ViewChild('decimalEditorTpl') decimalEditorTpl!: TemplateRef<any>;
  @ViewChild('booleanEditorTpl') booleanEditorTpl!: TemplateRef<any>;
  @ViewChild('colorEditorTpl') colorEditorTpl!: TemplateRef<any>;
  @ViewChild('textEditorTpl') textEditorTpl!: TemplateRef<any>;
  @ViewChild('textHtmlEditorTpl') textHtmlEditorTpl!: TemplateRef<any>;
  @ViewChild('paragraphEditorTpl') paragraphEditorTpl!: TemplateRef<any>;
  @ViewChild('richTextEditorTpl') richTextEditorTpl!: TemplateRef<any>;
  @ViewChild('dateEditorTpl') dateEditorTpl!: TemplateRef<any>;
  @ViewChild('timeEditorTpl') timeEditorTpl!: TemplateRef<any>;
  @ViewChild('intervalEditorTpl') intervalEditorTpl!: TemplateRef<any>;
  @ViewChild('listEditorTpl') listEditorTpl!: TemplateRef<any>;
  @ViewChild('geoNameEditorTpl') geoNameEditorTpl!: TemplateRef<any>;
  @ViewChild('geolocationEditorTpl') geolocationEditorTpl!: TemplateRef<any>;
  @ViewChild('linkEditorTpl') linkEditorTpl!: TemplateRef<any>;
  @ViewChild('regionPreviewEditorTpl') regionPreviewEditorTpl!: TemplateRef<any>;
  @ViewChild('uriEditorTpl') uriEditorTpl!: TemplateRef<any>;

  get propertyDefinition() {
    return JsLibPotentialError.setAs(this.myPropertyDefinition);
  }

  ngAfterViewInit() {
    this.templateFound.emit(this._getEditorTemplate());
  }

  private _getEditorTemplate(): TemplateRef<any> {
    switch (this.propertyDefinition.objectType) {
      case Constants.IntValue:
        return this.intEditorTpl;
      case Constants.DecimalValue:
        return this.decimalEditorTpl;
      case Constants.BooleanValue:
        return this.booleanEditorTpl;
      case Constants.ColorValue:
        return this.colorEditorTpl;
      case Constants.TextValue:
        return this._manageTextEditorValue();
      case Constants.DateValue:
        return this.dateEditorTpl;
      case Constants.TimeValue:
        return this.timeEditorTpl;
      case Constants.IntervalValue:
        return this.intervalEditorTpl;
      case Constants.ListValue:
        return this.listEditorTpl;
      case Constants.GeonameValue:
        return this.geoNameEditorTpl;
      case Constants.GeolocationValue:
        return this.geolocationEditorTpl;
      case Constants.LinkValue:
        return this.linkEditorTpl;
      case Constants.RegionPreviewValue:
        return this.regionPreviewEditorTpl;
      case Constants.UriValue:
        return this.uriEditorTpl;
      default: {
        throw Error(`Unrecognized property ${this.propertyDefinition.objectType}`);
      }
    }
  }

  private _manageTextEditorValue() {
    if (this.value === undefined) {
      return this._defaultTextEditorBehavior();
    }

    const value = this.value as ReadTextValueAsString | ReadTextValueAsXml | ReadTextValueAsHtml;

    if (value instanceof ReadTextValueAsString) {
      return this._defaultTextEditorBehavior();
    }

    if (value instanceof ReadTextValueAsXml && value.mapping === Constants.StandardMapping) {
      return this.richTextEditorTpl;
    }

    if (value instanceof ReadTextValueAsHtml) {
      return this.textHtmlEditorTpl;
    }

    throw new Error('The text value is not supported');
  }

  private _defaultTextEditorBehavior() {
    switch (this.propertyDefinition.guiElement) {
      case Constants.GuiRichText:
        return this.richTextEditorTpl;
      case Constants.GuiTextarea:
        return this.paragraphEditorTpl;
      default:
        return this.textEditorTpl;
    }
  }
}
