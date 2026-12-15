import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogConfig,
  MatDialogContent,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import {
  ApiResponseError,
  CanDoResponse,
  Cardinality,
  Constants,
  KnoraApiConnection,
  ReadOntology,
  ResourceClassDefinitionWithAllLanguages,
  StringLiteralV2,
} from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken, RouteConstants } from '@dasch-swiss/vre/core/config';
import { ProjectPageService } from '@dasch-swiss/vre/pages/project/project';
import { OntologyService, ProjectService } from '@dasch-swiss/vre/shared/app-helper-services';
import { ProgressIndicatorOverlayComponent } from '@dasch-swiss/vre/ui/progress-indicator';
import { StringifyStringLiteralPipe } from '@dasch-swiss/vre/ui/string-literal';
import { DialogHeaderComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { catchError, forkJoin, map, Observable, of, take } from 'rxjs';

export interface CardinalityChangeData {
  classIri: string;
  propertyIri: string;
  /** The class's and the property's labels, in the language the app shows. */
  classLabel: string;
  propertyLabel: string;
  /** Whether the property holds yes/no values, which are one each. */
  isBoolean: boolean;
  currentCardinality: Cardinality;
  targetCardinality: Cardinality;
}

/** A super-class or subclass whose cardinality the change would break, as the dialog names it. */
export interface ClassInTheWay {
  iri: string;
  /** Its labels in every language, shown in the app's; empty when its data model could not be read. */
  labels: StringLiteralV2[];
  /** Its name, where it has no label in any language. */
  name: string;
  ontologyLabel: string;
  /** The path and query to its data model on the Data models page; absent for one of another project. */
  link?: { path: string[]; queryParams: Record<string, string> };
}

/** How the dialog opens, as in the former Data models tab. */
export const cardinalityChangeDialogConfig = (data: CardinalityChangeData): MatDialogConfig<CardinalityChangeData> => ({
  data,
  autoFocus: false,
  minWidth: '800px',
  minHeight: '200px',
});

/**
 * Asks before a cardinality changes, as the former Data models tab did: it first asks the API whether the existing
 * resources allow the change, then either explains why not, or warns and asks. Closes with whether to change it.
 */
@Component({
  selector: 'app-cardinality-change-dialog',
  template: `
    @let d = 'pages.ontology.cardinalityDialog';
    <app-dialog-header
      [title]="d + '.title' | translate"
      [subtitle]="d + '.subtitle' | translate: { label: data.propertyLabel }" />
    <mat-dialog-content>
      <div class="cando-headline">
        @if (canDo() === undefined) {
          <app-progress-indicator-overlay class="floating-center" />
        }
        @if (canDo() === false) {
          <div class="mat-headline-6">{{ d + '.notPossible' | translate }}</div>
        }
      </div>
      @if (canDo() === false) {
        <div data-cy="cardinality-dialog-reason">
          @for (group of classesInTheWay(); track group.kind) {
            <p>{{ d + '.' + group.kind + 'Error' | translate }}</p>
            <ul data-cy="cardinality-dialog-classes-in-the-way" [attr.data-kind]="group.kind">
              @for (inTheWay of group.classes; track inTheWay.iri) {
                <li>
                  {{
                    d + '.classOf'
                      | translate: { className: (inTheWay.labels | appStringifyStringLiteral) || inTheWay.name }
                  }}
                  @if (inTheWay.link; as link) {
                    <a
                      [routerLink]="link.path"
                      [queryParams]="link.queryParams"
                      (click)="closeOnPlainClick($event)"
                      data-cy="cardinality-dialog-data-model-link"
                      >{{ inTheWay.ontologyLabel }}</a
                    >
                  } @else {
                    {{ inTheWay.ontologyLabel }}
                  }
                </li>
              }
            </ul>
          }
          @if (reason().detail) {
            <p>{{ reason().detail }}</p>
          }
          @if (reason().hint) {
            <p>{{ reason().hint }}</p>
          }
        </div>
      }
      @if (canDo()) {
        <div>
          <div class="cando-headline">
            <mat-icon aria-label="warn icon" fontIcon="warning_amber" color="accent" />
            <div class="mat-headline-6">{{ d + '.attention' | translate }}</div>
          </div>
          <div>{{ d + '.confirmMessage' | translate }}</div>
        </div>
      }
      <div mat-dialog-actions align="end">
        @if (canDo()) {
          <button mat-button (click)="dialogRef.close(false)">{{ 'ui.common.actions.no' | translate }}</button>
          <button mat-raised-button (click)="dialogRef.close(true)" data-cy="confirmation-button">
            {{ 'ui.common.actions.yes' | translate }}
          </button>
        }
        @if (canDo() === false) {
          <button mat-button (click)="dialogRef.close(false)">{{ 'ui.common.actions.close' | translate }}</button>
        }
      </div>
    </mat-dialog-content>
  `,
  styles: [
    `
      .cando-headline {
        display: flex;
        align-items: center;
      }

      .cando-headline mat-icon {
        vertical-align: middle;
        margin-right: 8px;
      }

      .mat-headline-6 {
        margin: 0;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DialogHeaderComponent,
    MatButton,
    MatDialogActions,
    MatDialogContent,
    MatIcon,
    ProgressIndicatorOverlayComponent,
    RouterLink,
    StringifyStringLiteralPipe,
    TranslatePipe,
  ],
})
export class CardinalityChangeDialogComponent implements OnInit {
  readonly data = inject<CardinalityChangeData>(MAT_DIALOG_DATA);
  readonly dialogRef = inject<MatDialogRef<CardinalityChangeDialogComponent, boolean>>(MatDialogRef);
  private readonly _api = inject<KnoraApiConnection>(DspApiConnectionToken);
  private readonly _translate = inject(TranslateService);
  private readonly _project = inject(ProjectPageService);
  private readonly _destroyRef = inject(DestroyRef);

  /** Whether the existing resources allow the change; undefined while the API is asked. */
  readonly canDo = signal<boolean | undefined>(undefined);
  readonly reason = signal({ detail: '', hint: '' });
  /** The super-classes and subclasses in the way, named and linked in place of the API's IRIs. */
  readonly classesInTheWay = signal<{ kind: 'superClass' | 'subclass'; classes: ClassInTheWay[] }[]>([]);

  /** From one value to several. */
  private get _toMultiple(): boolean {
    return isMultiple(this.data.targetCardinality) && !isMultiple(this.data.currentCardinality);
  }

  /** From optional to required. */
  private get _toRequired(): boolean {
    return isRequired(this.data.targetCardinality) && !isRequired(this.data.currentCardinality);
  }

  ngOnInit(): void {
    // A yes/no property holds one value.
    if (this.data.isBoolean && this._toMultiple) {
      this.canDo.set(false);
      return;
    }
    this._api.v2.onto
      .canReplaceCardinalityOfResourceClassWith(this.data.classIri, this.data.propertyIri, this.data.targetCardinality)
      .pipe(take(1))
      .subscribe({
        next: response => {
          if (response.canDo) this.canDo.set(true);
          else this._explain(response);
        },
        error: () => this.canDo.set(false),
      });
  }

  /**
   * Says why not. Where only super-classes or subclasses are in the way, they are named by their labels and data
   * models, which the API gives as IRIs; any other reason stays the API's. The refusal shows once its reason is known,
   * so the dialog does not stand empty while the classes' data models are read.
   */
  private _explain(response: CanDoResponse | ApiResponseError): void {
    const refuse = () => this.canDo.set(false);
    if (response instanceof ApiResponseError) {
      refuse();
      return;
    }
    const failures = response.cannotDoContext?.canSetCardinalityCheckFailure ?? [];
    const superClasses = failures.flatMap(f => f.canSetCardinalityOntologySuperClassCheckFailed ?? []).map(c => c.id);
    const subclasses = failures.flatMap(f => f.canSetCardinalityOntologySubclassCheckFailed ?? []).map(c => c.id);
    const onlyClasses =
      failures.length > 0 &&
      failures.every(
        f =>
          f.canSetCardinalityOntologySuperClassCheckFailed?.length ||
          f.canSetCardinalityOntologySubclassCheckFailed?.length
      );
    if (!onlyClasses) {
      this.reason.set(this._reasonOf(response.cannotDoReason));
      refuse();
      return;
    }
    this._classesInTheWay([...superClasses, ...subclasses])
      .pipe(takeUntilDestroyed(this._destroyRef))
      .subscribe({
        next: classes => {
          const inGroup = (iris: string[]) => classes.filter(c => iris.includes(c.iri));
          this.classesInTheWay.set(
            [
              { kind: 'superClass' as const, classes: inGroup(superClasses) },
              { kind: 'subclass' as const, classes: inGroup(subclasses) },
            ].filter(group => group.classes.length)
          );
        },
        // Refused all the same where the classes cannot be named.
        complete: refuse,
      });
  }

  /** Closes the dialog as its link leaves for the data model; one opened in another tab leaves the dialog open. */
  closeOnPlainClick(event: MouseEvent): void {
    if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    this.dialogRef.close(false);
  }

  /** The classes, each from its data model as read in every language; one that cannot be read keeps its name. */
  private _classesInTheWay(iris: string[]): Observable<ClassInTheWay[]> {
    const ontologyOf = (iri: string) => iri.split(Constants.HashDelimiter)[0];
    const ontologyIris = [...new Set(iris.map(ontologyOf))];
    const read = (iri: string) =>
      this._api.v2.onto.getOntology(iri, true).pipe(
        take(1),
        map(ontology => (ontology instanceof ReadOntology ? ontology : undefined)),
        catchError(() => of(undefined))
      );
    return forkJoin([
      forkJoin(ontologyIris.map(read)),
      this._project.currentProject$.pipe(
        take(1),
        catchError(() => of(undefined))
      ),
    ]).pipe(
      map(([ontologies, project]) =>
        iris.map(iri => {
          const ontologyIri = ontologyOf(iri);
          const ontology = ontologies[ontologyIris.indexOf(ontologyIri)];
          const definition = ontology?.classes[iri] as ResourceClassDefinitionWithAllLanguages | undefined;
          const ontologyName = OntologyService.getOntologyNameFromIri(ontologyIri);
          // The project's own data models are on its Data models page; a shared one is not.
          const ofProject = !!project && ontologyIri.split('/').includes(project.shortcode);
          return {
            iri,
            labels: definition?.labels ?? [],
            name: definition?.label || OntologyService.getNameFromIri(iri),
            ontologyLabel: ontology?.label || ontologyName,
            link: ofProject
              ? {
                  path: [
                    '/',
                    RouteConstants.project,
                    ProjectService.IriToUuid(project.id),
                    RouteConstants.dataModels,
                    RouteConstants.classes,
                  ],
                  queryParams: { [RouteConstants.ontologyParameter]: ontologyName },
                }
              : undefined,
          };
        })
      )
    );
  }

  /** The API's reason, said in the user's words where it is that existing values do not fit. */
  private _reasonOf(cannotDoReason = ''): { detail: string; hint: string } {
    const reason = { detail: cannotDoReason, hint: '' };
    if (!cannotDoReason.includes('is not included in the new cardinality')) return reason;
    const d = 'pages.ontology.cardinalityDialog';
    const labels = { className: this.data.classLabel, propertyLabel: this.data.propertyLabel };
    // Some resources have several values, where one is to be the most.
    if (!this._toMultiple) {
      reason.detail = this._translate.instant(`${d}.multiplePropertiesError`, labels);
      reason.hint = this._translate.instant(`${d}.multiplePropertiesHint`, labels);
    }
    // Some resources have none, where one is to be required.
    if (this._toRequired) {
      reason.detail = this._translate.instant(`${d}.missingPropertyError`, labels);
      reason.hint = this._translate.instant(`${d}.missingPropertyHint`, labels);
    }
    return reason;
  }
}

const isMultiple = (cardinality: Cardinality) => cardinality === Cardinality._0_n || cardinality === Cardinality._1_n;
const isRequired = (cardinality: Cardinality) => cardinality === Cardinality._1 || cardinality === Cardinality._1_n;
