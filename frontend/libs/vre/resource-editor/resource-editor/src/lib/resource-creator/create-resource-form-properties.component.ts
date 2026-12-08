import { Component, Input } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { GenerateProperty, PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { StringifyStringLiteralPipe } from '@dasch-swiss/vre/ui/string-literal';
import { FormValueArray } from '../properties/properties-display/property-value/form-value-array.type';
import { propertiesTypeMapping } from '../properties/properties-display/property-value/resource-payloads-mapping';
import { CreateResourceFormRowComponent } from './create-resource-form-row.component';
import { PropertyValuesCreatorComponent } from './property-values-creator.component';

@Component({
  selector: 'app-create-resource-form-properties',
  template: `
    @for (prop of myProperties; track prop.propDef.id) {
      <div style="border-top: 1px solid rgba(51, 103, 144, .1); padding: 16px 0">
        <app-create-resource-form-row
          [label]="
            (prop.propDef.labels | appStringifyStringLiteral) +
            (prop.guiDef.cardinality === cardinality._1 || prop.guiDef.cardinality === cardinality._1_n ? '*' : '')
          "
          [tooltip]="prop.propDef.comments | appStringifyStringLiteral">
          <app-property-values-creator
            [myProperty]="prop"
            [attr.data-cy]="'creator-row-' + prop.propDef.id"
            [collapsible]="isCollapsible(prop)"
            [formArray]="formGroup.controls[prop.propDef.id]"
            [resourceClassIri]="resourceClassIri"
            [projectIri]="projectIri"
            [projectShortcode]="projectShortcode"
            [descriptionsEnabled]="descriptionsEnabled" />
        </app-create-resource-form-row>
      </div>
    }
  `,
  styles: [
    `
      app-create-resource-form-row {
        display: block;
        margin-bottom: 8px;
      }
    `,
  ],
  imports: [CreateResourceFormRowComponent, PropertyValuesCreatorComponent, StringifyStringLiteralPipe],
})
export class CreateResourceFormPropertiesComponent {
  @Input({ required: true }) resourceClassIri!: string;
  @Input({ required: true }) projectIri!: string;
  @Input({ required: true }) projectShortcode!: string;
  @Input() descriptionsEnabled = false;
  @Input({ required: true }) formGroup!: FormGroup<{ [key: string]: FormValueArray }>;
  @Input({ required: true }) properties!: PropertyInfoValues[];

  get myProperties() {
    return this.properties?.filter(prop => propertiesTypeMapping.has(prop.propDef.objectType!)) ?? [];
  }

  protected readonly cardinality = Cardinality;

  protected isCollapsible(prop: PropertyInfoValues): boolean {
    return GenerateProperty.isSingleDescription(prop.propDef.id, this.resourceClassIri);
  }
}
