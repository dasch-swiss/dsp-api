import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  Pipe,
  PipeTransform,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDivider } from '@angular/material/divider';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatTooltip } from '@angular/material/tooltip';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import {
  LocalizationService,
  pickPreferredLanguageString,
  SortingHelper,
} from '@dasch-swiss/vre/shared/app-helper-services';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, filter, forkJoin, map, Observable, of, switchMap } from 'rxjs';
import { CanDo, injectDataModelEditing } from '../ontology-map/data-model-editor';
import { TabShadePipe } from '../ontology-map/tab-shade.pipe';
import { LanguageText } from '../sidenav/data-model-map/data-model-graph';
import { CanDoChecks } from './can-do-checks';
import { DataModelsRailState } from './data-models-rail-state';
import { LanguageTextsComponent } from './language-texts.component';
import { expandableIds, VocabularyNode, vocabularyRows, VocabularyRow, vocabularyUses } from './vocabulary-tree';

/** The query parameter naming the controlled vocabulary to open on arriving at Controlled vocabularies. */

/** A vocabulary's or value's texts with their language, for the language lines. */
@Pipe({ name: 'languageTexts' })
class LanguageTextsPipe implements PipeTransform {
  transform(texts: VocabularyNode['labels'] | undefined): LanguageText[] {
    return (texts ?? []).filter(text => !!text.language).map(text => ({ language: text.language!, value: text.value }));
  }
}

/**
 * Controlled vocabularies: the project's vocabularies in one tree table, each a line to open on its
 * values, and the values on theirs. A vocabulary names where the data model uses it. The search finds vocabularies and
 * values, opening what leads to them. To those who may edit, each line's menu adds, edits, moves and deletes values, in
 * the old list editor's dialogs.
 */
@Component({
  selector: 'app-data-model-lists',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    TabShadePipe,
    LanguageTextsComponent,
    LanguageTextsPipe,
    MatButton,
    MatDivider,
    MatFormField,
    MatIcon,
    MatIconButton,
    MatInput,
    MatMenu,
    MatMenuContent,
    MatMenuItem,
    MatMenuTrigger,
    MatPrefix,
    MatTooltip,
    TranslatePipe,
  ],
  template: `
    @let r = 'pages.dataModels';
    <div class="section">
      <div class="head">
        <h2>{{ r + '.lists' | translate }}</h2>
        <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
          <mat-icon matPrefix>search</mat-icon>
          <input
            #search
            matInput
            data-cy="data-model-lists-search"
            [placeholder]="r + '.findList' | translate"
            [attr.aria-label]="r + '.findList' | translate"
            (input)="query.set(search.value)" />
        </mat-form-field>
        <!-- For editors: a new vocabulary, made in the data model editor's dialog, then shown opened. -->
        @if (canCreate()) {
          <button
            mat-flat-button
            color="primary"
            type="button"
            class="create"
            data-cy="data-model-lists-create"
            (click)="createVocabulary()">
            <mat-icon>add</mat-icon>
            {{ r + '.createVocabulary' | translate }}
          </button>
        }
        <span class="spacer"></span>
        <button mat-button type="button" data-cy="data-model-lists-expand" (click)="toggleAll()">
          <mat-icon>{{ allExpanded() ? 'unfold_less' : 'unfold_more' }}</mat-icon>
          {{ (allExpanded() ? r + '.collapseAll' : r + '.expandAll') | translate }}
        </button>
      </div>

      <div class="table-box">
        <table class="tree" data-cy="data-model-lists" role="treegrid" [attr.aria-label]="r + '.lists' | translate">
          <colgroup>
            <col class="name-column" />
            <col />
            <col class="used-column" />
            @if (canEdit()) {
              <col class="actions-column" />
            }
          </colgroup>
          <thead>
            <tr>
              <th>{{ r + '.colVocabulary' | translate }}</th>
              <th>{{ r + '.colDescription' | translate }}</th>
              <th>{{ r + '.colUsedBy' | translate }}</th>
              @if (canEdit()) {
                <th class="actions-cell"></th>
              }
            </tr>
          </thead>
          <tbody>
            @for (row of rows(); track row.node.id) {
              <tr
                [class.vocabulary]="row.depth === 0"
                [attr.aria-level]="row.depth + 1"
                [attr.aria-expanded]="row.expandable ? row.expanded : null"
                data-cy="data-model-lists-row">
                <td>
                  <span class="node" [style.padding-left.px]="row.depth * 24">
                    @if (row.expandable) {
                      <button
                        type="button"
                        class="toggle"
                        [attr.aria-label]="(row.expanded ? r + '.collapseRow' : r + '.expandRow') | translate"
                        (click)="toggle(row)">
                        <mat-icon>{{ row.expanded ? 'expand_more' : 'chevron_right' }}</mat-icon>
                      </button>
                    } @else {
                      <span class="leaf" aria-hidden="true"></span>
                    }
                    @if (row.depth === 0) {
                      <mat-icon class="list-icon">format_list_bulleted</mat-icon>
                    }
                    <app-language-texts
                      class="node-label"
                      cyPrefix="data-model-lists"
                      [kind]="row.depth === 0 ? 'label' : 'description'"
                      [texts]="row.node.labels | languageTexts"
                      [shown]="row.label"
                      [highlight]="[query()]" />
                    @if (row.count) {
                      <span class="count">{{ row.count }}</span>
                    }
                  </span>
                </td>
                <td class="description">
                  @if (row.description) {
                    <app-language-texts
                      kind="description"
                      cyPrefix="data-model-lists"
                      [texts]="row.node.comments | languageTexts"
                      [shown]="row.description" />
                  } @else if (row.depth === 0) {
                    <span class="none">—</span>
                  }
                </td>
                <td>
                  @if (row.depth === 0) {
                    <span class="chips">
                      @for (use of uses().get(row.node.id) ?? []; track use.property) {
                        <span class="property-chip"
                          ><mat-icon>format_list_bulleted</mat-icon>{{ use.propertyLabel }}</span
                        >
                        @for (iri of use.classes; track iri) {
                          <span class="chip"
                            ><span
                              class="tab"
                              [style.background]="
                                state.colors().has(iri) ? (state.colors().get(iri) | tabShade) : null
                              "></span
                            ><span class="chip-label">{{ state.labelOf(iri) }}</span></span
                          >
                        }
                      } @empty {
                        <span class="none">{{ r + '.notUsed' | translate }}</span>
                      }
                    </span>
                  }
                </td>
                <!-- The row's actions, in a menu at the end of the row, as in the Classes and Properties tables. -->
                @if (canEdit()) {
                  <td class="actions-cell">
                    <button
                      mat-icon-button
                      type="button"
                      class="row-menu"
                      data-cy="data-model-lists-row-menu"
                      [attr.aria-label]="r + '.valueActions' | translate: { value: row.label }"
                      [matTooltip]="r + '.valueActions' | translate: { value: row.label }"
                      matTooltipShowDelay="600"
                      [matMenuTriggerFor]="actions"
                      [matMenuTriggerData]="{ row }"
                      (menuOpened)="checkDelete(row)">
                      <mat-icon>more_vert</mat-icon>
                    </button>
                  </td>
                }
              </tr>
            }
          </tbody>
        </table>
        <mat-menu #actions="matMenu">
          <ng-template matMenuContent let-row="row">
            @if (row.depth > 0) {
              <button mat-menu-item data-cy="data-model-lists-edit" (click)="editValue(row)">
                <mat-icon>edit</mat-icon>{{ r + '.editValue' | translate }}
              </button>
            }
            <button mat-menu-item data-cy="data-model-lists-add-inside" (click)="addInside(row)">
              <mat-icon>subdirectory_arrow_right</mat-icon>{{ r + '.addValueInside' | translate }}
            </button>
            @if (row.depth > 0) {
              <button mat-menu-item data-cy="data-model-lists-add-after" (click)="addAfter(row)">
                <mat-icon>playlist_add</mat-icon>{{ r + '.addValueAfter' | translate }}
              </button>
              <button mat-menu-item [disabled]="row.position === 0" (click)="move(row, -1)">
                <mat-icon>arrow_upward</mat-icon>{{ r + '.moveUp' | translate }}
              </button>
              <button mat-menu-item [disabled]="row.position === row.siblings - 1" (click)="move(row, 1)">
                <mat-icon>arrow_downward</mat-icon>{{ r + '.moveDown' | translate }}
              </button>
              <mat-divider />
              <!-- Deletes once the API says no resource uses the value or a value under it; why not, under it. -->
              @let check = deleteChecks().get(row.node.id);
              <button
                mat-menu-item
                class="delete"
                data-cy="data-model-lists-delete"
                [disabled]="!check || (!check.canDo && !check.failed)"
                (click)="deleteValue(row)">
                <mat-icon>delete</mat-icon>
                <span class="menu-text">
                  {{ r + '.deleteValue' | translate }}
                  @if (!check) {
                    <small>{{ r + '.checkingDelete' | translate }}</small>
                  } @else if (!check.canDo && !check.failed) {
                    <small data-cy="data-model-lists-cannot-delete">{{ r + '.cannotDeleteValue' | translate }}</small>
                  }
                </span>
              </button>
            }
          </ng-template>
        </mat-menu>

        @if (vocabularies() && rows().length === 0) {
          <p class="empty">{{ r + (vocabularies()!.length ? '.noMatch' : '.noLists') | translate }}</p>
        }
      </div>
    </div>
  `,
  styleUrl: './data-model-lists.component.css',
})
export class DataModelListsComponent {
  readonly state = inject(DataModelsRailState);
  private readonly _listApi = inject(ListApiService);
  private readonly _localization = inject(LocalizationService);
  private readonly _destroyRef = inject(DestroyRef);

  /** Whether each value can be deleted, as the API says once its menu opens; forgotten once a value changed. */
  private readonly _deleteChecks = new CanDoChecks(iri => this._canDeleteValue(iri), this._destroyRef);
  readonly deleteChecks = this._deleteChecks.results;

  private readonly _editing = injectDataModelEditing();
  /** Whether values can be added, edited, moved and deleted here. */
  readonly canEdit = computed(() => this.state.canEdit() && this._editing.canEditVocabularies);
  /** Whether "Create controlled vocabulary" shows: for editors, where the editor's dialogs are at hand. */
  readonly canCreate = computed(() => this.state.canEdit() && this._editing.canCreate);

  /** Creates a vocabulary in the project, then shows it opened, ready for its first values. */
  createVocabulary(): void {
    this._editing.createVocabulary(iri => {
      this.expanded.update(expanded => new Set(expanded).add(iri));
      this._reload.update(count => count + 1);
    });
  }

  /** Read the vocabularies again, once a value changed. */
  private readonly _reload = signal(0);

  readonly query = signal('');
  /** The vocabularies and values opened, by IRI. */
  readonly expanded = signal(new Set<string>());

  /**
   * Every vocabulary of the project with all its values; a vocabulary that cannot be read shows without them. Read
   * from the vocabularies as fetched, so a change of language sorts them again without reading them again.
   */
  private readonly _read = toSignal(
    toObservable(computed(() => ({ lists: this.state.fetchedLists(), reload: this._reload() }))).pipe(
      switchMap(({ lists }) => {
        if (!lists) return of(undefined);
        if (!lists.length) return of([]);
        return forkJoin(lists.map(list => this._readVocabulary(list as unknown as VocabularyNode)));
      })
    )
  );

  /** The vocabularies alphabetically by their label in the viewer's language; their values in the project's order. */
  readonly vocabularies = computed(() => {
    const read = this._read();
    return read && SortingHelper.sortVocabularies(read, this.state.language());
  });

  readonly rows = computed(() =>
    vocabularyRows(
      this.vocabularies() ?? [],
      this.expanded(),
      this.query(),
      node => this._text(node.labels) || node.name || node.id,
      node => this._text(node.comments)
    )
  );

  /** Where the data model shown uses each vocabulary. */
  readonly uses = computed(() => {
    const graph = this.state.graph();
    return graph ? vocabularyUses(graph) : new Map();
  });

  readonly allExpanded = computed(() => {
    const ids = expandableIds(this.vocabularies() ?? []);
    return ids.length > 0 && ids.every(id => this.expanded().has(id));
  });

  private readonly _search = viewChild<ElementRef<HTMLInputElement>>('search');

  constructor() {
    // Arriving on the page, typing finds what it lists.
    afterNextRender(() => this._search()?.nativeElement.focus());
  }

  toggle(row: VocabularyRow): void {
    this.expanded.update(expanded => {
      const next = new Set(expanded);
      if (!next.delete(row.node.id)) next.add(row.node.id);
      return next;
    });
  }

  /** Opens every vocabulary and value, or closes them all when they are. */
  toggleAll(): void {
    this.expanded.set(this.allExpanded() ? new Set() : new Set(expandableIds(this.vocabularies() ?? [])));
  }

  /** Adds a value at the end of the line's values, and opens the line to show it. */
  addInside(row: VocabularyRow): void {
    this._changed(this._editing.addVocabularyValue(row.node.id, row.node.children?.length ?? 0), row.node.id);
  }

  /** Adds a value right after the line, among its parent's values. */
  addAfter(row: VocabularyRow): void {
    if (row.parent) this._changed(this._editing.addVocabularyValue(row.parent, row.position + 1));
  }

  editValue(row: VocabularyRow): void {
    this._changed(this._editing.editVocabularyValue(row.node));
  }

  /** Moves the value one place up or down among its parent's values. */
  move(row: VocabularyRow, step: number): void {
    if (row.parent) this._changed(this._editing.moveVocabularyValue(row.node.id, row.parent, row.position + step));
  }

  /** Asks whether the value can be deleted, for its menu to say so; a vocabulary's menu has no "Delete". */
  checkDelete(row: VocabularyRow): void {
    if (row.depth > 0) this._deleteChecks.check(row.node.id);
  }

  deleteValue(row: VocabularyRow): void {
    this._changed(this._editing.deleteVocabularyValue(row.node));
  }

  /** Reads the vocabularies again once the change is saved, the line `open` opened to show it. */
  private _changed(saved: Observable<boolean>, open?: string): void {
    saved.pipe(filter(Boolean), takeUntilDestroyed(this._destroyRef)).subscribe(() => {
      if (open) this.expanded.update(expanded => new Set(expanded).add(open));
      // What was used may no longer be, and the other way round.
      this._deleteChecks.clear();
      this._reload.update(count => count + 1);
    });
  }

  private _canDeleteValue(iri: string): Observable<CanDo> {
    return this._listApi.canDelete(iri).pipe(
      map(response => ({ canDo: response.canDeleteList })),
      catchError(() => of({ canDo: false, failed: true }))
    );
  }

  private _text(texts: VocabularyNode['labels'] | undefined): string {
    return pickPreferredLanguageString(
      texts as Parameters<typeof pickPreferredLanguageString>[0],
      this._localization.currentLanguage
    );
  }

  private _readVocabulary(info: VocabularyNode): Observable<VocabularyNode> {
    return this._listApi.get(info.id).pipe(
      map(response => {
        const list = (response as unknown as { list?: { children?: VocabularyNode[] } }).list;
        return { ...info, children: list?.children ?? [] };
      }),
      catchError(() => of({ ...info, children: [] }))
    );
  }
}
