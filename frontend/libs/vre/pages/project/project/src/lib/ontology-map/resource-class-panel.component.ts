import { Clipboard } from '@angular/cdk/clipboard';
import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatTooltip } from '@angular/material/tooltip';
import { Cardinality, Constants } from '@dasch-swiss/dsp-js';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { CardProperty, ClassCardPropertyComponent } from '../data-models-rail/class-card-property.component';
import { DataModelGraph, DataModelProperty } from '../sidenav/data-model-map/data-model-graph';
import { representationIcon } from '../sidenav/resource-class-sidenav/representation-icon';
import { dataModelNameOf, localNameOf } from './ontology-graph-elements';

const CARDINALITY_KEY: Record<Cardinality, string> = {
  [Cardinality._1]: 'required',
  [Cardinality._0_1]: 'optional',
  [Cardinality._0_n]: 'many',
  [Cardinality._1_n]: 'oneOrMore',
};

/** A property of the class as a row of the class cards. */
function cardPropertyOf({ id, label, type, linkTarget, cardinality }: DataModelProperty): CardProperty {
  return {
    id,
    label,
    type,
    ...(linkTarget ? { linkTarget } : {}),
    multiple: cardinality === Cardinality._0_n || cardinality === Cardinality._1_n,
    required: cardinality === Cardinality._1 || cardinality === Cardinality._1_n,
  };
}

/**
 * The details of one class of a data model, docked beside the Ontology map: its description, a small map of the
 * classes it links to and is linked from, and its properties with their types and how many values they take.
 */
@Component({
  selector: 'app-resource-class-panel',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ClassCardPropertyComponent, MatButton, MatIcon, MatIconButton, MatTooltip, TranslatePipe],
  host: { '(keydown.escape)': 'closed.emit()' },
  template: `
    @let t = 'pages.ontologyMap.classPanel';
    @if (node(); as node) {
      <section class="panel" data-cy="class-panel" [attr.aria-label]="node.label">
        <header class="header">
          <mat-icon class="class-icon">{{ icon() }}</mat-icon>
          <div class="title">
            <h2 data-cy="class-panel-title">{{ node.label }}</h2>
            @if (elsewhere()) {
              <span class="kind" data-cy="class-panel-kind">{{
                builtIn() ? (t + '.builtIn' | translate) : (t + '.otherModel' | translate: { model: model() })
              }}</span>
            }
            <span class="name-line">
              <code class="name" data-cy="class-panel-name">{{ name() }}</code>
              <button
                type="button"
                class="copy"
                [attr.aria-label]="'pages.ontologyMap.copyName' | translate"
                [matTooltip]="'pages.ontologyMap.copyName' | translate"
                (click)="copyName(classIri())">
                <mat-icon>content_copy</mat-icon>
              </button>
            </span>
          </div>
          <button
            mat-icon-button
            data-cy="class-panel-close"
            [attr.aria-label]="t + '.close' | translate"
            [matTooltip]="t + '.close' | translate"
            (click)="closed.emit()">
            <mat-icon>close</mat-icon>
          </button>
        </header>

        @if (elsewhere()) {
          <!-- A class of another data model, or a built-in one: where it comes from, and how this one uses it. -->
          <p class="description" data-cy="class-panel-elsewhere">
            @if (builtIn()) {
              {{ t + '.builtInText' | translate }}
            } @else {
              {{ t + '.otherModelText' | translate: { current: currentModel(), model: model() } }}
            }
          </p>
        } @else if (node.description) {
          <p class="description">{{ node.description }}</p>
        }

        @if (!elsewhere()) {
          <div class="group">
            <h3>{{ t + '.properties' | translate: { count: properties().length } }}</h3>
            <!-- The rows of the class cards, alike in look: the class's own and inherited properties together, in its
                 form order. -->
            @if (all().length) {
              <ul class="props">
                @for (property of all(); track property.id) {
                  <li
                    appClassCardProperty
                    [property]="property"
                    [homeIri]="node.id"
                    [labelOf]="labelOfIri"
                    [reachable]="!!property.linkTarget && classIris().has(property.linkTarget)"
                    [classIri]="node.id"
                    [inherited]="inherited().has(property.id)"
                    [className]="node.label"
                    (mouseenter)="propertyHovered.emit(property.id)"
                    (mouseleave)="propertyHovered.emit(undefined)"
                    (goTo)="showClass($event)"></li>
                }
              </ul>
            } @else {
              <p class="none">{{ 'pages.dataModels.noProperties' | translate }}</p>
            }
          </div>
        }

        <!-- Kept in view at the bottom of the panel, however long the class's properties. -->
        <!-- Its resources to browse, or the data model it comes from to open. -->
        <div class="actions">
          <span class="spacer"></span>
          @if (!elsewhere()) {
            <button mat-stroked-button data-cy="class-panel-browse" (click)="browse.emit(classIri())">
              <mat-icon>open_in_new</mat-icon>
              {{ 'pages.ontology.resourceClassInfo.openInstances' | translate }}
            </button>
          } @else if (canOpenModel()) {
            <button
              mat-flat-button
              color="primary"
              data-cy="class-panel-open-model"
              (click)="openInModel.emit(classIri())">
              <mat-icon>open_in_new</mat-icon>
              {{ t + '.openIn' | translate: { model: model() } }}
            </button>
          }
        </div>
      </section>
    }
  `,
  styleUrl: './resource-class-panel.component.css',
})
export class ResourceClassPanelComponent {
  private readonly _clipboard = inject(Clipboard);
  private readonly _notification = inject(NotificationService);
  private readonly _translate = inject(TranslateService);

  /** The data model the class belongs to. */
  readonly graph = input.required<DataModelGraph>();
  /** IRI of the class to describe. */
  readonly classIri = input.required<string>();
  /** Label of the card for links that point at any resource, in the current language. */
  readonly anyResourceLabel = input('Any resource');
  /** A CSS background per class, for the map of its links; see `familyColors`. */
  readonly colors = input<Map<string, string>>(new Map());
  /** The name of the data model shown, for a class of another one to say which uses it. */
  readonly currentModel = input('');
  /** The names of the project's data models, which a class of another one can be opened in. */
  readonly models = input<readonly string[]>([]);

  /** The panel was closed. */
  readonly closed = output<void>();
  /** A linked class was clicked; emits its IRI, to describe it instead. */
  readonly classSelected = output<string>();
  /** "Browse resources" was clicked; emits the class IRI. */
  readonly browse = output<string>();
  /** A property row is hovered; emits its IRI, or `undefined` when the pointer leaves it. */
  readonly propertyHovered = output<string | undefined>();
  /** "Open in …" was clicked, on a class of another data model; emits its IRI, to show it in its own. */
  readonly openInModel = output<string>();

  readonly node = computed(() => this.graph().nodes.find(node => node.id === this.classIri()));

  /** The class's superclass, whose properties it has. */
  private readonly _parent = computed(() => {
    const graph = this.graph();
    const parent = graph.edges.find(edge => edge.kind === 'subclass' && edge.source === this.classIri())?.target;
    return parent ? graph.nodes.find(node => node.id === parent) : undefined;
  });
  /** The properties the class has from its superclass: removed on the superclass, not here. */
  readonly inherited = computed(() => new Set((this._parent()?.propertyDetails ?? []).map(property => property.id)));

  /** All its properties, own and inherited, as rows of the cards, in its form order. */
  readonly all = computed(() => this.properties().map(cardPropertyOf));
  readonly labelOfIri = (iri: string) => this.labelOf(iri);

  readonly properties = computed(() => this.node()?.propertyDetails ?? []);
  /** The data model's classes, which a link target opens. */
  readonly classIris = computed(
    () =>
      new Set(
        this.graph()
          .nodes.filter(node => node.kind === 'class')
          .map(node => node.id)
      )
  );
  readonly name = computed(() => this.nameOf(this.classIri()));
  readonly icon = computed(() => representationIcon(this.node()?.representationClass));

  /** Whether the class belongs to another data model, or comes with DSP: shown, not defined, in this one. */
  readonly elsewhere = computed(() => !!this.node() && this.node()!.kind !== 'class');
  /** The name of the data model it comes from, such as `biblio`. */
  readonly model = computed(() => (this.elsewhere() ? (dataModelNameOf(this.classIri()) ?? '') : ''));
  /** Whether it comes with DSP itself, in knora-api, rather than from a project's data model. */
  readonly builtIn = computed(() => this.classIri().startsWith(Constants.KnoraApiV2));
  /** Whether its data model is one of the project's, so it can be opened there. */
  readonly canOpenModel = computed(() => !this.builtIn() && this.models().includes(this.model()));

  showClass(iri: string): void {
    if (this.isNavigable(iri)) {
      this.classSelected.emit(iri);
    }
  }

  isNavigable(iri: string): boolean {
    return this.graph().nodes.some(node => node.id === iri && node.kind === 'class');
  }

  labelOf(iri: string): string {
    if (iri === Constants.Resource) return this.anyResourceLabel();
    return this.graph().nodes.find(node => node.id === iri)?.label ?? iri.substring(iri.lastIndexOf('#') + 1);
  }

  cardinalityKey(property: DataModelProperty): string {
    return CARDINALITY_KEY[property.cardinality];
  }

  /** The name in the data model, such as `linkToVideo`; for a class of another one, prefixed, as `biblio:Book`. */
  nameOf(iri: string): string {
    return this.elsewhere() && this.model() ? `${this.model()}:${localNameOf(iri)}` : localNameOf(iri);
  }

  copyName(iri: string): void {
    this._clipboard.copy(this.nameOf(iri));
    this._notification.openSnackBar(this._translate.instant('pages.ontologyMap.nameCopied'));
  }
}
