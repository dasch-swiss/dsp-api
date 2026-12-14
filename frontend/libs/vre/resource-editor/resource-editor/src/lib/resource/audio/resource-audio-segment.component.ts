import { AsyncPipe } from '@angular/common';
import { Component, Inject, Input, OnInit } from '@angular/core';
import { KnoraApiConnection, ReadIntervalValue, ReadResource } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { map, Observable, of } from 'rxjs';
import { ResourceHeaderComponent } from '../../header/resource-header.component';
import { ResourceRestrictionComponent } from '../../meta/resource-restriction.component';
import { PropertiesDisplayService } from '../../properties/properties-display/property-value/properties-display.service';
import { ResourceDefaultTabsComponent } from '../../properties/resource-default-tabs.component';
import { getAnnotatedResourceLink } from '../../representation/get-annotated-resource-link';
import { getFileValue } from '../../representation/get-file-value';
import { isPlaceholderFileValue } from '../../representation/is-placeholder-file-value';
import { RepresentationPlaceholderComponent } from '../../representation/representation-placeholder.component';
import { RepresentationRestrictedComponent } from '../../representation/representation-restricted.component';
import { ResourceLegalComponent } from '../../representation/resource-legal.component';
import { ResourceRepresentationContainerComponent } from '../../representation/resource-representation-container.component';
import { Segment } from '../../representation/segments/segment';
import { SegmentsService } from '../../representation/segments/segments.service';
import { AudioComponent } from './audio.component';

const IS_AUDIO_SEGMENT_OF_VALUE = 'http://api.knora.org/ontology/knora-api/v2#isAudioSegmentOfValue';
const HAS_SEGMENT_BOUNDS = 'http://api.knora.org/ontology/knora-api/v2#hasSegmentBounds';

@Component({
  selector: 'app-resource-audio-segment',
  template: `
    @let parentResource = parentResource$ | async;
    <app-resource-restriction [resource]="resource.res" [mediaResource]="parentResource" />
    <app-resource-header [resource]="resource" />
    @if (parentResource) {
      @if (getFileValue(parentResource); as file) {
        <app-resource-legal [fileValue]="file" />
        @if (isPlaceholder(parentResource)) {
          <app-representation-placeholder />
        } @else {
          <app-resource-representation-container height="small">
            <app-audio
              [src]="file"
              [parentResource]="parentResource"
              [start]="start"
              [overrideSegments]="currentSegments" />
          </app-resource-representation-container>
        }
      } @else {
        <app-representation-restricted />
      }
    } @else if (parentHidden) {
      <app-representation-restricted />
    }
    <app-resource-default-tabs [resource]="resource" style="display: block; margin-top: 50px" />
  `,
  providers: [PropertiesDisplayService, SegmentsService],
  imports: [
    AsyncPipe,
    ResourceRestrictionComponent,
    ResourceHeaderComponent,
    ResourceLegalComponent,
    RepresentationPlaceholderComponent,
    RepresentationRestrictedComponent,
    AudioComponent,
    ResourceRepresentationContainerComponent,
    ResourceDefaultTabsComponent,
  ],
})
export class ResourceAudioSegmentComponent implements OnInit {
  @Input({ required: true }) resource!: DspResource;

  parentResource$!: Observable<ReadResource>;
  parentHidden = false;
  start = 0;
  currentSegments: Segment[] = [];

  constructor(@Inject(DspApiConnectionToken) private readonly _dspApi: KnoraApiConnection) {}

  ngOnInit() {
    const linkValue = getAnnotatedResourceLink(this.resource.res, IS_AUDIO_SEGMENT_OF_VALUE);
    if (!linkValue) {
      this.parentHidden = true;
      this.parentResource$ = of();
      return;
    }
    const bounds = this.resource.res.properties[HAS_SEGMENT_BOUNDS]?.[0] as ReadIntervalValue | undefined;
    if (bounds?.start != null) {
      this.start = bounds.start;
    }
    if (bounds) {
      this.currentSegments = [
        {
          resource: this.resource,
          row: 0,
          label: this.resource.res.label,
          hasSegmentBounds: bounds,
          hasSegmentOfValue: linkValue,
          hasComment: undefined,
          hasDescription: undefined,
          hasKeyword: undefined,
          hasTitle: undefined,
        },
      ];
    }
    this.parentResource$ = this._dspApi.v2.res
      .getResource(linkValue.linkedResourceIri)
      .pipe(map(r => r as ReadResource));
  }

  getFileValue(resource: ReadResource) {
    return getFileValue(resource);
  }

  isPlaceholder(resource: ReadResource) {
    return isPlaceholderFileValue(getFileValue(resource));
  }
}
