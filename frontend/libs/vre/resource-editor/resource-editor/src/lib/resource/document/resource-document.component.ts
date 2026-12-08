import { Component, Input } from '@angular/core';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { ResourceHeaderComponent } from '../../header/resource-header.component';
import { ResourceRestrictionComponent } from '../../meta/resource-restriction.component';
import { PropertiesDisplayService } from '../../properties/properties-display/property-value/properties-display.service';
import { ResourceDefaultTabsComponent } from '../../properties/resource-default-tabs.component';
import { getFileValue } from '../../representation/get-file-value';
import { isPlaceholderFileValue } from '../../representation/is-placeholder-file-value';
import { RepresentationPlaceholderComponent } from '../../representation/representation-placeholder.component';
import { RepresentationRestrictedComponent } from '../../representation/representation-restricted.component';
import { ResourceLegalComponent } from '../../representation/resource-legal.component';
import { ResourceRepresentationContainerComponent } from '../../representation/resource-representation-container.component';
import { DocumentComponent } from './document.component';

@Component({
  selector: 'app-resource-document',
  template: `
    @if (resource.res.userHasPermission === 'RV' && fileValue) {
      <app-resource-restriction />
    }
    <app-resource-header [resource]="resource" />
    @if (fileValue; as file) {
      <app-resource-legal [fileValue]="file" />
      @if (isPlaceholder) {
        <app-representation-placeholder />
      } @else {
        <app-resource-representation-container height="small">
          <app-document [src]="file" [parentResource]="resource.res" />
        </app-resource-representation-container>
      }
    } @else {
      <app-representation-restricted />
    }
    <app-resource-default-tabs [resource]="resource" style="display: block; margin-top: 50px" />
  `,
  providers: [PropertiesDisplayService],
  imports: [
    ResourceRestrictionComponent,
    ResourceHeaderComponent,
    ResourceLegalComponent,
    RepresentationPlaceholderComponent,
    RepresentationRestrictedComponent,
    DocumentComponent,
    ResourceRepresentationContainerComponent,
    ResourceDefaultTabsComponent,
  ],
})
export class ResourceDocumentComponent {
  @Input({ required: true }) resource!: DspResource;

  get fileValue() {
    return getFileValue(this.resource.res);
  }

  get isPlaceholder() {
    return isPlaceholderFileValue(this.fileValue);
  }
}
