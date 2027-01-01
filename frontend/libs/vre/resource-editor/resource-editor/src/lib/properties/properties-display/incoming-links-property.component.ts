import { AsyncPipe, SlicePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Inject, Input, OnInit } from '@angular/core';
import { KnoraApiConnection, ReadResource, ReadResourceSequence } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { AppError } from '@dasch-swiss/vre/core/error-handler';
import { AppProgressIndicatorComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { TranslatePipe } from '@ngx-translate/core';
import { expand, map, Observable, of, reduce, startWith, switchMap, takeWhile, tap } from 'rxjs';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { IncomingOrStandoffLink } from './incoming-link.interface';
import { IncomingResourcePagerComponent } from './incoming-resource-pager.component';
import { IncomingStandoffLinkValueComponent } from './incoming-standoff-link-value.component';
import { PropertyRowComponent } from './property-value/property-row.component';
import { sortByKeys } from './property-value/sortByKeys';

@Component({
  selector: 'app-incoming-links-property',
  template: `
    @if (incomingLinks$ | async; as links) {
      @if (links.length > 0) {
        <app-property-row
          [tooltip]="'resourceEditor.propertiesDisplay.incomingLinkTooltip' | translate"
          [label]="'resourceEditor.propertiesDisplay.incomingLinkLabel' | translate"
          [borderBottom]="true"
          [isEmptyRow]="false">
          <app-incoming-standoff-link-value
            [links]="links | slice: pageIndex * pageSize : (pageIndex + 1) * pageSize" />
          @if (links.length > pageSize) {
            <app-incoming-resource-pager
              [pageIndex]="pageIndex"
              [pageSize]="pageSize"
              [itemsNumber]="links.length"
              (pageChanged)="pageChanged($event)" />
          }
        </app-property-row>
      }
    } @else {
      <app-property-row
        [tooltip]="'resourceEditor.propertiesDisplay.incomingLinkTooltip' | translate"
        [label]="'resourceEditor.propertiesDisplay.incomingLinkLabel' | translate"
        [borderBottom]="true"
        [singleRow]="false"
        [isEmptyRow]="true"
        [loading]="true">
        <div style="display: inline-block; padding-top: 12px">
          <app-progress-indicator [compact]="true" />
        </div>
      </app-property-row>
    }
  `,

  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    AsyncPipe,
    SlicePipe,
    TranslatePipe,
    PropertyRowComponent,
    IncomingStandoffLinkValueComponent,
    IncomingResourcePagerComponent,
    AppProgressIndicatorComponent,
  ],
})
export class IncomingLinksPropertyComponent implements OnInit {
  @Input({ required: true }) resource!: ReadResource;

  incomingLinks$!: Observable<IncomingOrStandoffLink[]>;
  pageSize = 25;
  pageIndex = 0;

  constructor(
    @Inject(DspApiConnectionToken)
    private _dspApi: KnoraApiConnection,
    private readonly _resourceFetcher: ResourceFetcherService
  ) {}

  ngOnInit() {
    this.incomingLinks$ = this._resourceFetcher.incomingResourceGone$.pipe(
      startWith(undefined),
      switchMap(() => this._getIncomingLinksRecursively$(this.resource.id)),
      tap(links => {
        const lastPageIndex = Math.max(Math.ceil(links.length / this.pageSize) - 1, 0);
        this.pageIndex = Math.min(this.pageIndex, lastPageIndex);
      })
    );
  }

  pageChanged(page: number) {
    this.pageIndex = page;
  }

  private _getIncomingLinksRecursively$(resourceId: string) {
    let offset = 0;

    return this._dspApi.v2.search.doSearchIncomingLinks(resourceId, offset).pipe(
      expand(sequence => {
        if (!sequence.mayHaveMoreResults) {
          return of(sequence);
        }
        offset += 1;
        return this._dspApi.v2.search.doSearchIncomingLinks(resourceId, offset) as Observable<ReadResourceSequence>;
      }),
      takeWhile(response => response.resources.length > 0 && response.mayHaveMoreResults, true),
      reduce((all: ReadResource[], data) => all.concat(data.resources), []),
      map(incomingResources => {
        const incomingLinks = incomingResources.map(resource =>
          IncomingLinksPropertyComponent.createIncomingOrStandoffLink(resource)
        );
        return sortByKeys(incomingLinks, ['project', 'label']);
      })
    );
  }

  static createIncomingOrStandoffLink(resource: ReadResource): IncomingOrStandoffLink {
    const resourceIdPathOnly = resource.id.match(/[^\/]*\/[^\/]*$/);
    if (!resourceIdPathOnly) {
      throw new AppError('Resource id is not in the expected format');
    }

    return {
      label: resource.label,
      uri: `/resource/${resourceIdPathOnly[0]}`,
      iri: resource.id,
      project: resource.resourceClassLabel ? resource.resourceClassLabel : '',
    };
  }
}
