import { Inject, Injectable } from '@angular/core';
import { Constants, KnoraApiConnection, ReadResource } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { AppError } from '@dasch-swiss/vre/core/error-handler';
import { DspResource, filterUndefined, generateDspResource } from '@dasch-swiss/vre/shared/app-common';
import { BehaviorSubject, map, shareReplay, Subject, switchMap } from 'rxjs';
import { ResourceUtil } from './resource.util';

@Injectable()
export class ResourceFetcherService {
  private _resourceSubject = new BehaviorSubject<DspResource | undefined>(undefined);
  resource$ = this._resourceSubject.asObservable();

  resourceVersion?: string | null = null;

  userCanEdit$ = this.resource$.pipe(
    map(resource => resource && !this.resourceVersion && ResourceUtil.userCanEdit(resource.res))
  );

  userCanDelete$ = this.resource$.pipe(
    map(resource => resource && !this.resourceVersion && ResourceUtil.userCanDelete(resource.res))
  );

  attachedUser$ = this.resource$.pipe(
    filterUndefined(),
    switchMap(resource => this._userApiService.get(resource.res.attachedToUser).pipe(map(response => response.user)))
  );

  project$ = this.resource$.pipe(
    filterUndefined(),
    switchMap(resource => this._adminApiService.getAdminProjectsIriProjectiri(resource.res.attachedToProject)),
    map(v => v.project),
    shareReplay({ bufferSize: 1, refCount: true })
  );

  projectIri$ = this.project$.pipe(map(project => project.id as unknown as string));
  projectShortcode$ = this.project$.pipe(map(project => project.shortcode as unknown as string));
  descriptionsEnabled$ = this.project$.pipe(map(project => project.resourceDescriptionsEnabled === true));

  _scrollToTop = new Subject<void>();
  scrollToTop$ = this._scrollToTop.asObservable();

  private readonly _erasedSubject = new Subject<void>();
  readonly erased$ = this._erasedSubject.asObservable();

  private readonly _incomingResourceGoneSubject = new Subject<ReadResource>();
  readonly incomingResourceGone$ = this._incomingResourceGoneSubject.asObservable();

  constructor(
    @Inject(DspApiConnectionToken) private readonly _dspApiConnection: KnoraApiConnection,
    private readonly _adminApiService: AdminAPIApiService,
    private readonly _userApiService: UserApiService
  ) {}

  loadResource(resourceIri: string, resourceVersion?: string) {
    this.resourceVersion = resourceVersion;
    this._getResource(resourceIri, resourceVersion).subscribe(resource => {
      this._resourceSubject.next(resource);
    });
  }

  /**
   * Adopt a resource the caller has already fetched, without issuing a request. `reload()` and the
   * subtree's action bubble assume a first emission, so a host mounting editor components over a held
   * resource must call this before the subtree renders. Safe to call again with a newer copy.
   */
  prime(resource: DspResource) {
    this._resourceSubject.next(resource);
  }

  reload() {
    const resourceIri = this._resourceSubject.value?.res.id;
    if (!resourceIri) {
      throw new AppError('Resource IRI is not found');
    }
    this.loadResource(resourceIri);
  }

  resourceErased(resource: ReadResource) {
    if (resource.id === this._resourceSubject.value?.res.id) {
      this._erasedSubject.next();
    } else {
      this._incomingResourceGone(resource);
    }
  }

  resourceDeleted(resource: ReadResource) {
    if (resource.id === this._resourceSubject.value?.res.id) {
      this.reload();
    } else {
      this._incomingResourceGone(Object.assign(new ReadResource(), resource, { type: Constants.DeletedResource }));
    }
  }

  scrollToTop() {
    this._scrollToTop.next();
  }

  linkedResourceDeleted(resource: ReadResource) {
    if (resource.type === Constants.DeletedResource) {
      this.resourceDeleted(resource);
    } else {
      this.resourceErased(resource);
    }
  }

  private _incomingResourceGone(resource: ReadResource) {
    this._incomingResourceGoneSubject.next(resource);
    this.reload();
  }

  private _getResource(resourceIri: string, resourceVersion?: string) {
    return this._dspApiConnection.v2.res.getResource(resourceIri, resourceVersion).pipe(map(generateDspResource));
  }
}
