import { AsyncPipe } from '@angular/common';
import { Component, Inject, Input, OnInit } from '@angular/core';
import { Constants, KnoraApiConnection, ReadFileValue, ReadResource } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { EMPTY, map, Observable } from 'rxjs';
import { ResourceHeaderComponent } from '../../header/resource-header.component';
import { ResourceRestrictionComponent } from '../../meta/resource-restriction.component';
import { PropertiesDisplayService } from '../../properties/properties-display/property-value/properties-display.service';
import { ResourceDefaultTabsComponent } from '../../properties/resource-default-tabs.component';
import { getAnnotatedResourceLink } from '../../representation/get-annotated-resource-link';
import { getFileValue } from '../../representation/get-file-value';
import { RegionService } from '../../representation/region.service';
import { RepresentationRestrictedComponent } from '../../representation/representation-restricted.component';
import { ResourceRepresentationContainerComponent } from '../../representation/resource-representation-container.component';
import { StillImageComponent } from '../still-image/still-image.component';

@Component({
  selector: 'app-resource-annotation',
  template: `
    @let parent = parent$ | async;
    <app-resource-restriction [resource]="resource.res" [mediaResource]="parent?.resource ?? null" />
    <app-resource-header [resource]="resource" />
    @if (parentHidden) {
      <app-representation-restricted />
    } @else if (parent) {
      @if (parent.file) {
        <app-resource-representation-container>
          <app-still-image [resource]="parent.resource" [compoundMode]="false" [showLeftToolbar]="false" />
        </app-resource-representation-container>
      } @else {
        <app-representation-restricted />
      }
    }
    <app-resource-default-tabs [resource]="resource" style="display: block; margin-top: 50px" />
  `,
  providers: [PropertiesDisplayService, RegionService],
  imports: [
    AsyncPipe,
    ResourceRestrictionComponent,
    ResourceHeaderComponent,
    ResourceRepresentationContainerComponent,
    RepresentationRestrictedComponent,
    StillImageComponent,
    ResourceDefaultTabsComponent,
  ],
})
export class ResourceAnnotationComponent implements OnInit {
  @Input({ required: true }) resource!: DspResource;

  /** The image the region annotates, with its file, which is null when withheld. */
  parent$!: Observable<{ resource: ReadResource; file: ReadFileValue | null }>;
  parentHidden = false;

  constructor(
    private readonly _regionService: RegionService,
    @Inject(DspApiConnectionToken) private readonly _dspApi: KnoraApiConnection
  ) {}

  ngOnInit() {
    this._regionService.initializeWithRegions([this.resource]);
    this._regionService.selectRegion(this.resource.res.id);
    const link = getAnnotatedResourceLink(this.resource.res, Constants.IsRegionOfValue);
    if (!link) {
      this.parentHidden = true;
      this.parent$ = EMPTY;
      return;
    }
    this.parent$ = this._dspApi.v2.res.getResource(link.linkedResourceIri).pipe(
      map(r => r as ReadResource),
      map(resource => ({ resource, file: getFileValue(resource) }))
    );
  }
}
