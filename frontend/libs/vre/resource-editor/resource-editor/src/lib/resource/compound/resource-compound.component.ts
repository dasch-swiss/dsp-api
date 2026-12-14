import { AsyncPipe } from '@angular/common';
import { Component, Input, OnChanges } from '@angular/core';
import { DspCompoundPosition, DspResource } from '@dasch-swiss/vre/shared/app-common';
import { ResourceHeaderComponent } from '../../header/resource-header.component';
import { ResourceRestrictionComponent } from '../../meta/resource-restriction.component';
import { PropertiesDisplayService } from '../../properties/properties-display/property-value/properties-display.service';
import { RegionService } from '../../representation/region.service';
import { CompoundViewerComponent } from './compound-viewer.component';
import { CompoundService } from './compound.service';
import { ResourceCompoundTabsComponent } from './resource-compound-tabs.component';

@Component({
  selector: 'app-resource-compound',
  template: `
    @let page = compoundService.incomingResource$ | async;
    <app-resource-restriction [resource]="resource.res" [mediaResource]="page?.res ?? null" />
    <app-resource-header [resource]="resource" />
    <app-compound-viewer />
    <app-resource-compound-tabs [resource]="resource" style="display: block; margin-top: 50px" />
  `,
  providers: [CompoundService, RegionService, PropertiesDisplayService],
  imports: [
    AsyncPipe,
    ResourceRestrictionComponent,
    ResourceHeaderComponent,
    CompoundViewerComponent,
    ResourceCompoundTabsComponent,
  ],
})
export class ResourceCompoundComponent implements OnChanges {
  @Input({ required: true }) resource!: DspResource;
  @Input({ required: true }) compoundCount!: number;

  constructor(readonly compoundService: CompoundService) {}

  ngOnChanges() {
    this.compoundService.reset();
    this.compoundService.onInit(new DspCompoundPosition(this.compoundCount), this.resource);
  }
}
