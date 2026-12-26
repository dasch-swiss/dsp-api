import {
  ChangeDetectorRef,
  Component,
  ElementRef,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  OnInit,
  Output,
  ViewChild,
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiResponseError, Constants, ReadResource } from '@dasch-swiss/dsp-js';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { AppProgressIndicatorComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { filter, Subject, takeUntil } from 'rxjs';
import { ResourceVersionWarningComponent } from './meta/resource-version-warning.component';
import { ResourceFetcherService } from './representation/resource-fetcher.service';
import { ResourceUtil } from './representation/resource.util';
import { ResourceDispatcherComponent } from './resource-dispatcher.component';

type HideReason = 'NotFound' | 'Deleted' | 'Unauthorized' | null;

@Component({
  selector: 'app-resource-fetcher',
  template: `
    <div #scrollTarget>
      @if (outdatedVersion) {
        <app-resource-version-warning
          [resourceVersion]="outdatedVersion"
          (navigateToCurrentVersion)="navigateToCurrentVersion()" />
      }

      @if (!hideStatus) {
        @if (resource) {
          <app-resource-dispatcher [resource]="resource" [annotationIri]="annotationIri" />
        } @else {
          <app-progress-indicator />
        }
      } @else {
        <div style="display: flex; justify-content: center; padding: 16px">
          @if (hideStatus === 'NotFound') {
            <h3>{{ 'resourceEditor.notFound' | translate }}</h3>
          }
          @if (hideStatus === 'Unauthorized') {
            <h3>{{ 'resourceEditor.unauthorized' | translate }}</h3>
          }
          @if (hideStatus === 'Deleted') {
            <div style="text-align: center">
              <h3>{{ 'resourceEditor.deleted' | translate }}</h3>
              @if (resource?.res.deleteComment; as comment) {
                <h4>"{{ comment }}"</h4>
              }
            </div>
          }
        </div>
      }
    </div>
  `,
  providers: [ResourceFetcherService],
  imports: [TranslatePipe, ResourceVersionWarningComponent, ResourceDispatcherComponent, AppProgressIndicatorComponent],
})
export class ResourceFetcherComponent implements OnInit, OnChanges, OnDestroy {
  @Input({ required: true }) resourceIri!: string;
  @Output() afterResourceDeleted = new EventEmitter<ReadResource>();
  @ViewChild('scrollTarget') scrollTarget!: ElementRef;

  resource?: DspResource;
  hideStatus: HideReason = null;
  annotationIri: string | null = null;

  /**
   * The version the warning banner announces, set only once the resource has loaded and the
   * requested version turns out to be an older one.
   *
   * The `version` query param cannot drive the banner directly: it is readable on the very first
   * render, whereas deciding whether it is *outdated* needs `lastModificationDate` off the fetched
   * resource. Binding the param made the banner appear and then vanish for a version that turned
   * out to be current — which is what an ARK to a never-modified resource always produces, since
   * its version is the creation date and there is no `lastModificationDate` to compare against
   * (DEV-7208).
   */
  outdatedVersion?: string;

  private _destroy$ = new Subject<void>();

  get resourceVersion() {
    return this._route.snapshot.queryParamMap.get('version') || undefined;
  }

  constructor(
    private readonly _resourceFetcherService: ResourceFetcherService,
    private readonly _notification: NotificationService,
    private readonly _route: ActivatedRoute,
    private readonly _router: Router,
    private readonly _translateService: TranslateService,
    private readonly _cdr: ChangeDetectorRef
  ) {}

  /** Re-read this resource from dsp-api, for changes made outside the subtree that owns it. A no-op before the first load. */
  reload() {
    if (this.resource) {
      this._resourceFetcherService.reload();
    }
  }

  ngOnInit() {
    if (this.resourceVersion && !ResourceUtil.versionIsValid(this.resourceVersion)) {
      this._translateService.get('resourceEditor.versionNotValid').subscribe(v => {
        this._notification.openSnackBar(v);
      });
    }

    this._resourceFetcherService.resource$
      .pipe(
        filter(resource => !!resource),
        takeUntil(this._destroy$)
      )
      .subscribe({
        next: resource => {
          if (resource?.res.type === Constants.DeletedResource) {
            this.hideStatus = 'Deleted';
            this.resource = resource;
            // A deleted resource has no version to compare against, so keep announcing whatever
            // version was asked for rather than silently dropping the banner.
            this.outdatedVersion = this.resourceVersion;
            this.afterResourceDeleted.emit(resource.res);
            return;
          }

          this.hideStatus = null;
          this.resource = resource;
          this.annotationIri = this._route.snapshot.queryParamMap.get(RouteConstants.annotationQueryParam) ?? null;

          const normalizeToCompactFormat = (isoDate: string): string => {
            return isoDate.replace(/[-:.]/g, '');
          };

          const hasResourceVersionOfLatestVersion =
            (!!this.resourceVersion &&
              this.resourceVersion === normalizeToCompactFormat(resource?.res.lastModificationDate || '')) ||
            (!!this.resourceVersion && !resource?.res.lastModificationDate);

          // Resolved before the first change detection that can paint the banner, so an
          // up-to-date version never flashes one on its way to being purged.
          this.outdatedVersion = hasResourceVersionOfLatestVersion ? undefined : this.resourceVersion;

          this._cdr.detectChanges();

          if (hasResourceVersionOfLatestVersion) {
            this._purgeVersionParam();
          }
        },
        error: err => {
          if (err instanceof ApiResponseError && err.status === 404) {
            this.hideStatus = 'NotFound';
            return;
          }

          if (err instanceof ApiResponseError && err.status === 403) {
            this.hideStatus = 'Unauthorized';
            return;
          }

          throw err;
        },
      });

    this._resourceFetcherService.erased$.pipe(takeUntil(this._destroy$)).subscribe(() => {
      const erased = this.resource?.res;
      this.hideStatus = 'NotFound';
      this.resource = undefined;
      this.outdatedVersion = undefined;
      this.afterResourceDeleted.emit(erased);
    });

    this._resourceFetcherService.incomingResourceGone$
      .pipe(takeUntil(this._destroy$))
      .subscribe(resource => this.afterResourceDeleted.emit(resource));

    this._resourceFetcherService.scrollToTop$.pipe(takeUntil(this._destroy$)).subscribe(() => {
      this.scrollTarget?.nativeElement.scrollIntoView({
        behavior: 'smooth',
        block: 'start',
      });
    });
  }

  ngOnChanges() {
    this.hideStatus = null;
    this.resource = undefined;
    this.outdatedVersion = undefined;
    this._resourceFetcherService.loadResource(this.resourceIri, this.resourceVersion);
  }

  navigateToCurrentVersion() {
    this.outdatedVersion = undefined;
    this._purgeVersionParam();
    this._resourceFetcherService.loadResource(this.resourceIri);
  }

  private _purgeVersionParam() {
    this._router.navigate([], {
      queryParams: { version: null },
      queryParamsHandling: 'merge',
    });
  }

  ngOnDestroy() {
    this._destroy$.next();
    this._destroy$.complete();
  }
}
