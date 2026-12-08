import { Component, computed, inject, Input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { DspResource, GenerateProperty, PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { StringifyStringLiteralPipe } from '@dasch-swiss/vre/ui/string-literal';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { IncomingLinksPropertyComponent } from './incoming-links-property.component';
import { PropertyRowComponent } from './property-value/property-row.component';
import { PropertyValuesWithFootnotesComponent } from './property-value/property-values-with-footnotes.component';
import { StandoffLinksPropertyComponent } from './standoff-links-property.component';

@Component({
  selector: 'app-properties-display',
  template: `
    @let properties = editableProperties();
    @if (properties.length > 0) {
      @for (prop of properties; track $index; let last = $last) {
        <app-property-row
          [isEmptyRow]="prop.values.length === 0"
          [borderBottom]="true"
          [tooltip]="prop.propDef.comments | appStringifyStringLiteral"
          [prop]="prop"
          [singleRow]="false"
          [attr.data-cy]="'row-' + prop.propDef.id"
          [label]="
            (prop.propDef.labels | appStringifyStringLiteral) +
            (prop.guiDef.cardinality === cardinality._1 || prop.guiDef.cardinality === cardinality._1_n ? '*' : '')
          ">
          <app-property-values-with-footnotes [prop]="prop" [resource]="resource.res" />
        </app-property-row>
      }
    } @else {
      <app-property-row label="info" [borderBottom]="false" [isEmptyRow]="false">
        <div>This resource has no defined properties.</div>
      </app-property-row>
    }

    <app-standoff-links-property [resource]="resource" />
    <app-incoming-links-property [resource]="resource.res" />
  `,
  imports: [
    PropertyRowComponent,
    PropertyValuesWithFootnotesComponent,
    StandoffLinksPropertyComponent,
    IncomingLinksPropertyComponent,
    StringifyStringLiteralPipe,
  ],
})
export class PropertiesDisplayComponent {
  @Input({ required: true }) set resource(value: DspResource) {
    this._resource.set(value);
  }
  get resource(): DspResource {
    return this._resource()!;
  }
  @Input() linkToNewTab?: string;
  @Input() parentResourceId = '';

  protected readonly cardinality = Cardinality;

  private readonly _resource = signal<DspResource | undefined>(undefined);

  // Switched off until the project loads; existing descriptions are shown either way.
  private readonly _descriptionsEnabled = toSignal(inject(ResourceFetcherService).descriptionsEnabled$, {
    initialValue: false,
  });

  readonly editableProperties = computed<PropertyInfoValues[]>(() => {
    const resource = this._resource();
    if (!resource) {
      return [];
    }
    return GenerateProperty.withDescriptionRule(
      resource.resProps.filter(prop => prop.propDef.isEditable),
      resource.res.type,
      this._descriptionsEnabled()
    );
  });
}
