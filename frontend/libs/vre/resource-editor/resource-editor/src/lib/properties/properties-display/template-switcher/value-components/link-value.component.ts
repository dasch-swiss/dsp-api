import {
  ChangeDetectorRef,
  Component,
  ElementRef,
  Inject,
  Input,
  OnInit,
  ViewChild,
  ViewContainerRef,
} from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatAutocomplete, MatAutocompleteTrigger } from '@angular/material/autocomplete';
import { MatOptgroup, MatOption } from '@angular/material/core';
import { MatDialog } from '@angular/material/dialog';
import { MatError, MatFormField, MatHint } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import {
  KnoraApiConnection,
  ReadLinkValue,
  ReadResource,
  ReadValue,
  ResourceClassDefinition,
} from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken, DspDialogConfig } from '@dasch-swiss/vre/core/config';
import { AppProgressIndicatorComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { HumanReadableErrorPipe } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';
import { EMPTY, expand, filter, finalize, from, Subject, switchMap, takeUntil } from 'rxjs';
import type { CreateResourceDialogComponent, CreateResourceDialogProps } from '../create-resource-dialog.component';
import { LinkValueDataService } from './link-value-data.service';

interface ResourceGroup {
  classIri: string;
  classLabel: string;
  resources: ReadResource[];
}

@Component({
  selector: 'app-link-value',
  imports: [
    MatFormField,
    MatInput,
    ReactiveFormsModule,
    TranslatePipe,
    MatAutocompleteTrigger,
    MatAutocomplete,
    MatOptgroup,
    MatOption,
    MatHint,
    MatError,
    HumanReadableErrorPipe,
    AppProgressIndicatorComponent,
    MatIcon,
  ],
  template: `
    <mat-form-field style="width: 100%">
      <input
        #input
        matInput
        [formControl]="control"
        [attr.aria-label]="'resourceEditor.templateSwitcher.linkValue.label' | translate"
        [placeholder]="'resourceEditor.templateSwitcher.linkValue.placeholder' | translate"
        data-cy="link-input"
        (focus)="hasBeenFocused = true"
        (input)="onInputValueChange()"
        [matAutocomplete]="auto" />
      <mat-autocomplete
        #auto="matAutocomplete"
        requireSelection
        [displayWith]="displayResource.bind(this)"
        (closed)="handleNonSelectedValues()">
        @if (groupedResources.length === 0 && !loading && hasSearched) {
          <mat-option [disabled]="true">{{
            'resourceEditor.templateSwitcher.linkValue.noResults' | translate
          }}</mat-option>
        }
        @for (rc of linkValueDataService.resourceClasses; track trackByResourceClassFn($index, rc)) {
          <mat-option (click)="openCreateResourceDialog($event, rc.id, rc.label)">
            <mat-icon>add</mat-icon>
            {{ 'resourceEditor.templateSwitcher.linkValue.createNew' | translate }}: {{ rc.label }}
          </mat-option>
        }
        @for (group of groupedResources; track group.classIri) {
          @if (linkValueDataService.resourceClasses.length > 1) {
            <mat-optgroup [label]="group.classLabel" class="link-value-class-group">
              @for (res of group.resources; track res.id) {
                <mat-option [value]="res.id">{{ res.label }}</mat-option>
              }
            </mat-optgroup>
          } @else {
            @for (res of group.resources; track res.id) {
              <mat-option [value]="res.id">{{ res.label }}</mat-option>
            }
          }
        }
        @if (loading) {
          <mat-option [disabled]="true">
            <app-progress-indicator />
          </mat-option>
        }
      </mat-autocomplete>
      @if (showsSearchHelp) {
        <mat-hint data-cy="link-search-help">{{
          'resourceEditor.resourceProperties.valueComponents.searchHelp' | translate
        }}</mat-hint>
      }
      @if (control.errors; as errors) {
        <mat-error>{{ errors | humanReadableError }}</mat-error>
      }
    </mat-form-field>
  `,
  providers: [LinkValueDataService],
  styles: `
    .link-value-class-group {
      --mat-optgroup-label-text-size: 0.85em;
      --mat-optgroup-label-text-weight: 500;
      --mat-optgroup-label-text-color: rgba(0, 0, 0, 0.6);
    }
  `,
})
export class LinkValueComponent implements OnInit {
  private static readonly MIN_SEARCH_LENGTH = 3;

  private cancelPreviousSearchRequest$ = new Subject<void>();

  @Input({ required: true }) control!: FormControl<string | null>;
  @Input({ required: true }) propIri!: string;
  @Input({ required: true }) resourceClassIri!: string;
  @Input({ required: true }) projectIri!: string;
  @Input({ required: true }) projectShortcode!: string;
  @Input() descriptionsEnabled = false;
  @Input() defaultValue?: ReadValue;
  @ViewChild(MatAutocompleteTrigger) autoComplete!: MatAutocompleteTrigger;
  @ViewChild('input') input!: ElementRef<HTMLInputElement>;

  loading = false;
  hasBeenFocused = false;
  useDefaultValue = true;
  hasSearched = false;
  groupedResources: ResourceGroup[] = [];
  readResource?: ReadResource;

  constructor(
    @Inject(DspApiConnectionToken)
    private _dspApiConnection: KnoraApiConnection,
    private _dialog: MatDialog,
    private _cd: ChangeDetectorRef,
    public linkValueDataService: LinkValueDataService,
    private _viewContainerRef: ViewContainerRef
  ) {}

  /**
   * The "type 3 letters" help from the first focus on, until enough is typed to search or a resource
   * is chosen (whose label may well be shorter). It does not go away on blur: that would move
   * whatever is below the field while it is being clicked.
   */
  get showsSearchHelp(): boolean {
    const text = this.input?.nativeElement.value ?? '';
    const showsChosenResource = text !== '' && text === this.displayResource(this.control.value);
    return this.hasBeenFocused && !showsChosenResource && text.length < LinkValueComponent.MIN_SEARCH_LENGTH;
  }

  ngOnInit() {
    this._getResourceProperties();
  }

  handleNonSelectedValues() {
    if (this.input.nativeElement.value !== this.displayResource(this.control.value)) {
      this.input.nativeElement.value = '';
    }
    if (!this.control.value) {
      this.groupedResources = [];
      this.hasSearched = false;
    }
  }

  onInputValueChange() {
    this.groupedResources = [];
    const searchTerm = this.input.nativeElement.value;
    if (!this.readResource || searchTerm?.length < LinkValueComponent.MIN_SEARCH_LENGTH) {
      return;
    }

    this.loading = true;
    this.hasSearched = true;
    this._search(searchTerm);
  }

  openCreateResourceDialog(event: any, resourceClassIri: string, resourceType: string) {
    let myResourceId: string;
    event.stopPropagation();

    from(import('../create-resource-dialog.component').then(m => m.CreateResourceDialogComponent))
      .pipe(
        switchMap(CreateResourceDialogComponent =>
          this._dialog
            .open<CreateResourceDialogComponent, CreateResourceDialogProps, string>(CreateResourceDialogComponent, {
              ...DspDialogConfig.dialogDrawerConfig(
                {
                  resourceType,
                  resourceClassIri,
                  projectIri: this.projectIri,
                  projectShortcode: this.projectShortcode,
                  descriptionsEnabled: this.descriptionsEnabled,
                },
                true
              ),
              minWidth: 800,
              viewContainerRef: this._viewContainerRef,
            })
            .afterClosed()
        ),
        filter(resourceId => {
          if (!resourceId) {
            this.control.reset();
            return false;
          }
          return true;
        }),
        switchMap(resourceId => {
          myResourceId = resourceId as string;
          return this._dspApiConnection.v2.res.getResource(myResourceId);
        })
      )
      .subscribe(res => {
        this.groupedResources = this.groupByClass([res as ReadResource]);
        this.control.setValue(myResourceId);
        this.autoComplete.closePanel();
        this._cd.detectChanges();
      });
  }

  trackByResourceClassFn = (index: number, item: ResourceClassDefinition) => `${index}-${item.id}`;

  displayResource(resId: string | null): string {
    if (this.useDefaultValue) {
      return (this.defaultValue as unknown as ReadLinkValue | undefined)?.strval ?? '';
    }

    if (resId === null) return '';
    for (const group of this.groupedResources) {
      const found = group.resources.find(res => res.id === resId);
      if (found) return found.label;
    }
    return '';
  }

  private _search(searchTerm: string) {
    let offset = 0;
    let allResources: ReadResource[] = [];
    this.cancelPreviousSearchRequest$.next();
    const resourceClassIri = this._getRestrictToResourceClass(this.readResource as ReadResource)!;

    this._searchApi(searchTerm, offset, resourceClassIri)
      .pipe(
        takeUntil(this.cancelPreviousSearchRequest$),
        expand(response => {
          if (response.mayHaveMoreResults) {
            offset += 1;
            return this._searchApi(searchTerm, offset, resourceClassIri);
          } else {
            return EMPTY;
          }
        }),
        finalize(() => {
          this.loading = false;
          this._cd.detectChanges();
        })
      )
      .subscribe(response => {
        allResources = [...allResources, ...response.resources];
        this.groupedResources = this.groupByClass(allResources);
        this._cd.detectChanges();
      });
  }

  private _searchApi = (searchTerm: string, offset: number, resourceClassIri: string) =>
    this._dspApiConnection.v2.search.doSearchByLabel(searchTerm, offset, {
      limitToResourceClass: resourceClassIri,
      limitToProject: this.projectIri,
    });

  private _getRestrictToResourceClass(resource: ReadResource) {
    const linkType = resource.getLinkPropertyIriFromLinkValuePropertyIri(this.propIri);
    return resource.entityInfo.properties[linkType].objectType;
  }

  private _getResourceProperties() {
    const ontologyIri = this.resourceClassIri.split('#')[0];
    this._dspApiConnection.v2.ontologyCache
      .reloadCachedItem(ontologyIri)
      .pipe(switchMap(() => this._dspApiConnection.v2.ontologyCache.getResourceClassDefinition(this.resourceClassIri)))
      .subscribe(onto => {
        const readResource = new ReadResource();
        readResource.entityInfo = onto;
        this.readResource = readResource;

        this.linkValueDataService.onInit(ontologyIri, readResource, this.propIri);
        this.useDefaultValue = false;
        this._cd.detectChanges();
      });
  }

  private groupByClass(resources: ReadResource[]): ResourceGroup[] {
    const groups = new Map<string, ResourceGroup>();

    resources.forEach(res => {
      const group = groups.get(res.type) ?? {
        classIri: res.type,
        classLabel: res.resourceClassLabel ?? '',
        resources: [],
      };

      group.resources.push(res);
      groups.set(res.type, group);
    });

    return [...groups.values()];
  }
}
