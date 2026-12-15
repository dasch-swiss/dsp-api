import { LiveAnnouncer } from '@angular/cdk/a11y';
import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  ElementRef,
  inject,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { DefaultClass, DefaultResourceClasses } from '@dasch-swiss/vre/shared/app-helper-services';
import { ProgressIndicatorOverlayComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { injectDataModelEditing } from '../ontology-map/data-model-editor';
import { ClassRow } from '../ontology-map/ontology-graph-elements';
import { DataModelClassCardsComponent, PropertyOrder } from './data-model-class-cards.component';
import { DataModelsRailState } from './data-models-rail-state';
import { debounced } from './debounced';

/** How long a saved order waits for the data model to be read again before the page is given back anyway. */
const RELOAD_TIMEOUT_MS = 15_000;

/**
 * Data models › Resource classes: the data model's classes as cards, one per class with its properties, by label. A
 * search finds a class by its name, its file or its properties.
 */
@Component({
  selector: 'app-data-model-classes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DataModelClassCardsComponent,
    MatButton,
    MatFormField,
    MatIcon,
    MatInput,
    MatMenu,
    MatMenuItem,
    MatMenuTrigger,
    MatPrefix,
    ProgressIndicatorOverlayComponent,
    TranslatePipe,
  ],
  template: `
    @let r = 'pages.dataModels';
    <!-- While a new order saves and the data model is read again, nothing else can be changed: not by pointer, under
         the overlay, nor by keyboard. -->
    <div class="section" [attr.inert]="saving() ? '' : null">
      <!-- On one line: the title, the search and the create button; the tools, small, on a line under it. -->
      <div class="head one-line">
        <!-- The title, and the data model under it. -->
        <div class="title">
          <h2>{{ r + '.classes' | translate }}</h2>
          <span class="subtitle">{{ state.selected()?.label }}</span>
        </div>
        @if (!state.noDataModel()) {
          <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
            <mat-icon matPrefix>search</mat-icon>
            <input
              #search
              matInput
              data-cy="data-model-classes-search"
              [placeholder]="r + '.findInCards' | translate"
              [attr.aria-label]="r + '.findInCards' | translate"
              (input)="typed.set(search.value)" />
          </mat-form-field>
          <!-- For editors: a class of the kind picked, made in the data model editor's dialog. -->
          @if (canCreate()) {
            <button
              mat-flat-button
              color="primary"
              type="button"
              class="create"
              data-cy="data-model-classes-create"
              [matMenuTriggerFor]="createMenu">
              <mat-icon>add</mat-icon>
              {{ r + '.createClass' | translate }}
            </button>
            <mat-menu #createMenu="matMenu">
              @for (kind of classKinds; track kind.iri) {
                <button
                  mat-menu-item
                  type="button"
                  [attr.data-cy]="'data-model-classes-create-' + kind.label"
                  (click)="createClass(kind)">
                  <mat-icon>{{ kind.icon }}</mat-icon>
                  {{ kind.label }}
                </button>
              }
            </mat-menu>
          }
          <div class="tools">
            @if (rows().length) {
              <button mat-button type="button" data-cy="data-model-class-cards-fold" (click)="toggleAllCards()">
                <mat-icon>{{ allCardsOpen() ? 'unfold_less' : 'unfold_more' }}</mat-icon>
                {{ (allCardsOpen() ? r + '.collapseAll' : r + '.expandAll') | translate }}
              </button>
            }
          </div>
        }
      </div>

      @if (!state.noDataModel()) {
        <!-- Nothing to show: said under the title and the data model's name, above the cards. -->
        @if (state.graph() && rows().length === 0) {
          @if (state.classRows().length) {
            <p class="empty">{{ r + '.noMatch' | translate }}</p>
          } @else {
            <!-- A new data model; for editors, how to add its first class. -->
            <div class="empty" data-cy="data-model-classes-none">
              <p class="none-title">{{ r + '.noClasses' | translate }}</p>
              @if (canCreate()) {
                <p class="none-hint">{{ r + '.noClassesCreate' | translate }}</p>
              }
            </div>
          }
        }

        <app-data-model-class-cards
          class="cards-box"
          [rows]="rows()"
          [classes]="state.classRows()"
          [labelOf]="labelOf"
          [canEdit]="state.canEdit()"
          [canReorder]="editing.canReorder"
          [descriptionsEnabled]="state.descriptionsEnabled()"
          [query]="query()"
          [style.--card-width.px]="cardWidth()"
          data-density="comfortable"
          [(folded)]="foldedCards"
          (reorder)="reorderProperties($event)"
          (editClass)="edit($event)"
          (editProperty)="editing.editProperty($event)" />
      } @else {
        <p class="empty" data-cy="data-model-classes-no-data-model">{{ r + '.noDataModel' | translate }}</p>
      }
    </div>
    @if (saving()) {
      <app-progress-indicator-overlay data-cy="data-model-classes-saving" />
    }
  `,
  styleUrl: './data-model-classes.component.css',
})
export class DataModelClassesComponent {
  readonly state = inject(DataModelsRailState);
  private readonly _translate = inject(TranslateService);
  private readonly _announcer = inject(LiveAnnouncer);
  readonly editing = injectDataModelEditing();
  private readonly _destroyRef = inject(DestroyRef);

  /** The cards folded to their title: none at first, so every class shows its properties, as in the Data models tab. */
  readonly foldedCards = signal(new Set<string>());
  readonly allCardsOpen = computed(() => {
    const rows = this.rows();
    return rows.length > 0 && rows.every(row => !this.foldedCards().has(row.id));
  });

  /**
   * Whether a new order is being saved: from the drop until the data model is read again, the save fails, or the
   * reading takes longer than {@link RELOAD_TIMEOUT_MS}. Only {@link reorderProperties} sets it, only
   * {@link _endSaving} clears it.
   */
  readonly saving = signal(false);
  /** The class rows shown when the order was saved; the data model read again replaces them. */
  private _rowsAtSave?: ClassRow[];
  private _reloadTimer?: ReturnType<typeof setTimeout>;

  /** Saves the form order a property was dragged to on a card; the data model is then read again. */
  reorderProperties({ classIri, propertyIris }: PropertyOrder): void {
    this.saving.set(true);
    this._announcer.announce(this._translate.instant('pages.dataModels.savingOrder'));
    this.editing
      .reorderProperties(classIri, propertyIris)
      .pipe(takeUntilDestroyed(this._destroyRef))
      .subscribe({
        next: saved => (saved ? this._awaitReload() : this._notSaved(classIri)),
        error: () => this._notSaved(classIri),
      });
  }

  /** Saved: waits for the data model read again, which the saving started, but not for ever. */
  private _awaitReload(): void {
    // Rows from a reading still on its way when the order was dropped do not count: the save's reading replaces it.
    this._rowsAtSave = this.state.classRows();
    this._reloadTimer = setTimeout(() => this._endSaving(true), RELOAD_TIMEOUT_MS);
  }

  /** Not saved: the cards show the saved order again; the editor has said why. */
  private _notSaved(classIri: string): void {
    this._cards()?.forgetOrder(classIri);
    this._endSaving(false);
  }

  private _endSaving(saved: boolean): void {
    clearTimeout(this._reloadTimer);
    this._rowsAtSave = undefined;
    this.saving.set(false);
    if (saved) this._announcer.announce(this._translate.instant('pages.dataModels.orderSaved'));
  }

  toggleAllCards(): void {
    this.foldedCards.set(this.allCardsOpen() ? new Set(this.rows().map(row => row.id)) : new Set());
  }

  /** The kinds of class to create, as the data model editor offers them. */
  readonly classKinds = DefaultResourceClasses.data;
  /** Whether "Create resource class" shows: for editors, where the editor's dialogs are at hand. */
  readonly canCreate = computed(() => this.state.canEdit() && this.editing.canCreate);

  /** Creates a class of that kind in the data model shown; it then shows among the cards. */
  createClass(kind: DefaultClass): void {
    const ontologyIri = this.state.selected()?.iri;
    if (!ontologyIri) return;
    this.editing.createClass(ontologyIri, kind, () => undefined);
  }

  /** A class's label from its IRI, for the cards. */
  readonly labelOf = (iri: string) => this.state.labelOf(iri);

  /** What is typed in the search; the search runs on it once typing pauses. */
  readonly typed = signal('');
  readonly query = debounced(this.typed);

  /** The cards' least width: room for the checkboxes' words on each row, at the comfortable rows' bigger sizes. */
  readonly cardWidth = signal(440).asReadonly();

  /** The classes whose name, file or properties have the searched text, in any language; by label, as the properties. */
  readonly rows = computed(() => {
    const query = this.query().trim().toLowerCase();
    return this.state
      .classRows()
      .filter(row => !query || this._has(row, query))
      .sort((a, b) => a.label.localeCompare(b.label) || a.name.localeCompare(b.name));
  });

  private readonly _search = viewChild<ElementRef<HTMLInputElement>>('search');
  private readonly _cards = viewChild(DataModelClassCardsComponent);

  constructor() {
    // Arriving on the page, typing finds what it lists.
    afterNextRender(() => this._search()?.nativeElement.focus());
    // The data model read again after a saved order gives the page back.
    effect(() => {
      const rows = this.state.classRows();
      untracked(() => {
        if (this._rowsAtSave && rows !== this._rowsAtSave) this._endSaving(true);
      });
    });
    this._destroyRef.onDestroy(() => clearTimeout(this._reloadTimer));
  }

  /** Edits the class in the data model editor's dialog; see `injectDataModelEditing`. */
  edit(iri: string): void {
    this.editing.editClass(iri);
  }

  /** Whether what a card shows of a class has the searched text: its names, its file or its properties. */
  private _has(row: ClassRow, query: string): boolean {
    const has = (text: string | undefined) => !!text && text.toLowerCase().includes(query);
    const hasClass = (iri: string | undefined) => !!iri && has(this.state.labelOf(iri));
    return (
      has(row.label) ||
      has(row.name) ||
      row.labels.some(text => has(text.value)) ||
      hasClass(row.superclass) ||
      (!!row.representation &&
        has(this._translate.instant(`pages.ontologyMap.islands.fileKinds.${row.representation}`))) ||
      row.propertyList.some(
        property =>
          has(property.label) ||
          has(property.id.substring(property.id.lastIndexOf('#') + 1)) ||
          hasClass(property.linkTarget)
      )
    );
  }
}
