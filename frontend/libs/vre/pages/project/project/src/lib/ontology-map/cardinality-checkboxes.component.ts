import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  signal,
  ViewEncapsulation,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatCheckbox } from '@angular/material/checkbox';
import { MatIcon } from '@angular/material/icon';
import { MatTooltip } from '@angular/material/tooltip';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { TranslatePipe } from '@ngx-translate/core';
import { DATA_MODEL_EDITOR, injectDataModelEditing } from './data-model-editor';

/** A cardinality from its two checkboxes, as the Data models tab reads them. */
function cardinalityFrom(multiple: boolean, required: boolean): Cardinality {
  if (required) return multiple ? Cardinality._1_n : Cardinality._1;
  return multiple ? Cardinality._0_n : Cardinality._0_1;
}

/** Whether a cardinality allows several values, and whether it requires one. */
function checkboxesOf(cardinality: Cardinality): { multiple: boolean; required: boolean } {
  return {
    multiple: cardinality === Cardinality._0_n || cardinality === Cardinality._1_n,
    required: cardinality === Cardinality._1 || cardinality === Cardinality._1_n,
  };
}

type Box = 'multiple' | 'required';

/**
 * A property's cardinality on a class as the Data models tab shows it: two checkboxes, "Multiple values" and
 * "Required". `labelled` writes the words beside each box; without, the card names the two columns once. Where it can
 * change, ticking a box opens the dialog that asks the API whether the new cardinality is allowed, gives the API's
 * reason or asks to confirm, and saves it. Only a yes/no property's "Multiple values" greys out, as it never can.
 */
@Component({
  selector: 'app-cardinality-checkboxes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  // Unencapsulated, to size Material's box and label inside the checkbox; every rule starts at the element's tag.
  encapsulation: ViewEncapsulation.None,
  imports: [MatCheckbox, MatIcon, MatTooltip, TranslatePipe],
  host: {
    '[class.labelled]': 'labelled()',
    '[class.ticked-only]': 'tickedOnly()',
    '[class.icons]': "appearance() === 'icons'",
  },
  template: `
    @let c = 'pages.ontology.cardinality';
    @if (appearance() === 'icons') {
      <!-- A star for "Required", a stack for "Multiple values": each switches on a click. -->
      @for (box of iconOrder; track box) {
        @let label = c + '.' + (box === 'multiple' ? 'multipleValues' : 'required') | translate;
        @let on = state()[box];
        <!-- The icons carry no words: the tooltip names them. -->
        <span class="box" [matTooltip]="label">
          <button
            type="button"
            class="icon-toggle"
            [class.star]="box === 'required'"
            [class.on]="on"
            [attr.data-cy]="'cardinality-toggle-' + box"
            [attr.aria-label]="label"
            [attr.aria-pressed]="on"
            [disabled]="!changeable() || saving() || blockedBoxes()[box]"
            (click)="toggle(box)">
            @if (box === 'required') {
              <span class="star-glyph" aria-hidden="true">*</span>
            } @else {
              <mat-icon aria-hidden="true">layers</mat-icon>
            }
          </button>
        </span>
      }
    } @else {
      @for (box of boxes; track box) {
        @let label = c + '.' + (box === 'multiple' ? 'multipleValues' : 'required') | translate;
        <span class="box" [class.unticked]="!state()[box]">
          <mat-checkbox
            color="primary"
            [attr.data-cy]="'cardinality-' + box"
            [checked]="state()[box]"
            [disabled]="!changeable() || saving() || blockedBoxes()[box]"
            [aria-label]="label"
            (change)="toggle(box, $event.source)">
            @if (labelled()) {
              {{ label }}
            }
          </mat-checkbox>
        </span>
      }
    }
  `,
  styleUrl: './cardinality-checkboxes.component.css',
})
export class CardinalityCheckboxesComponent {
  readonly cardinality = input.required<Cardinality>();
  /** The value type, as `DataModelProperty.type` names it: a `Boolean` holds one value at most. */
  readonly type = input('');
  readonly propertyIri = input('');
  /** The class the cardinality is on, when it can change here. */
  readonly classIri = input<string | undefined>(undefined);
  /** Whether it can change here: for editors, on the class's own properties. */
  readonly changeable = input(false);
  /** Whether each box carries its words; else the card names the columns. */
  readonly labelled = input(false);
  /** As checkboxes, or as a star and a stack that switch on a click. */
  readonly appearance = input<'checkboxes' | 'icons'>('checkboxes');
  /** Whether only the ticked boxes show, the others appearing on hover. */
  readonly tickedOnly = input(false);

  // Only where the app provides the data model editor: without it, nothing here changes.
  private readonly _editing = inject(DATA_MODEL_EDITOR, { optional: true }) ? injectDataModelEditing() : undefined;
  private readonly _destroyRef = inject(DestroyRef);

  readonly boxes: Box[] = ['multiple', 'required'];
  /** The star after a label comes first, as the card reads it; then the stack. */
  readonly iconOrder: Box[] = ['required', 'multiple'];
  readonly state = computed(() => checkboxesOf(this.cardinality()));
  readonly saving = signal(false);

  /** The cardinality ticking or unticking the box would give. */
  private _next(box: Box): Cardinality {
    const { multiple, required } = this.state();
    return box === 'multiple' ? cardinalityFrom(!multiple, required) : cardinalityFrom(multiple, !required);
  }

  /** A yes/no property's "Multiple values" never changes; every other box asks the API once clicked. */
  readonly blockedBoxes = computed<Record<Box, boolean>>(() => ({
    multiple: this.type() === 'Boolean',
    required: false,
  }));

  /**
   * Saves the cardinality the ticked or unticked box gives, in the dialog that asks the API, then gives its reason why
   * not or asks to confirm; the data model is then read again. Not saved, the box goes back.
   */
  toggle(box: Box, checkbox?: MatCheckbox): void {
    const classIri = this.classIri();
    const editing = this._editing;
    if (!classIri || !editing) return;
    this.saving.set(true);
    editing
      .setCardinality(classIri, this.propertyIri(), this._next(box))
      .pipe(takeUntilDestroyed(this._destroyRef))
      .subscribe({
        next: saved => {
          if (!saved && checkbox) checkbox.checked = this.state()[box];
        },
        complete: () => this.saving.set(false),
        error: () => {
          if (checkbox) checkbox.checked = this.state()[box];
          this.saving.set(false);
        },
      });
  }
}
