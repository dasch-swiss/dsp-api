import { animate, state, style, transition, trigger } from '@angular/animations';
import { Component, DestroyRef, inject, Input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatTooltip } from '@angular/material/tooltip';
import { ListNode } from '@dasch-swiss/dsp-js';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { DspDialogConfig } from '@dasch-swiss/vre/core/config';
import { LocalizationService, pickPreferredLanguageString } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { MultiLanguages } from '@dasch-swiss/vre/ui/string-literal';
import { DIALOG_LARGE, DialogService } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { catchError, EMPTY, filter, of, switchMap, timer } from 'rxjs';
import { ListItemService } from '../list-item/list-item.service';
import {
  CreateListItemDialogComponent,
  CreateListItemDialogProps,
} from '../list-item-form/edit-list-item/create-list-item-dialog.component';
import {
  EditListItemDialogComponent,
  EditListItemDialogProps,
} from '../list-item-form/edit-list-item/edit-list-item-dialog.component';
import { isListNodeInUseRefusal } from '../list-node-in-use';

/** How long the pointer rests on a node before the API is asked whether it can be deleted: sweeping asks nothing. */
const CHECK_DELAY_MS = 400;

@Component({
  selector: 'app-action-bubble',
  template: ` <div class="action-bubble" [@simpleFadeAnimation]="'in'">
    <div class="button-container d-flex">
      @if (position > 0) {
        <button
          mat-button
          [matTooltip]="_translate.instant('pages.ontology.list.actionBubble.moveUp')"
          (click)="$event.stopPropagation(); repositionNode('up')"
          class="reposition up">
          <mat-icon>arrow_upward</mat-icon>
        </button>
      }
      @if (position < length - 1) {
        <button
          mat-button
          [matTooltip]="_translate.instant('pages.ontology.list.actionBubble.moveDown')"
          (click)="$event.stopPropagation(); repositionNode('down')"
          class="reposition down">
          <mat-icon>arrow_downward</mat-icon>
        </button>
      }
      <button
        mat-button
        [matTooltip]="_translate.instant('pages.ontology.list.actionBubble.insertChild')"
        (click)="$event.stopPropagation(); askToInsertNode()"
        class="insert">
        <mat-icon>vertical_align_top</mat-icon>
      </button>
      <button
        mat-button
        class="edit"
        [matTooltip]="_translate.instant('pages.ontology.list.actionBubble.edit')"
        (click)="$event.stopPropagation(); askToEditNode()">
        <mat-icon>edit</mat-icon>
      </button>
      <!-- Disabled but focusable, so keyboard and screen reader users reach the tooltip saying why. -->
      @let deleteHint =
        (canDelete() === false ? 'pages.dataModels.cannotDeleteValue' : 'pages.ontology.list.actionBubble.delete')
          | translate;
      <button
        mat-button
        class="delete"
        disabledInteractive
        [disabled]="canDelete() === false"
        [matTooltip]="deleteHint"
        [attr.aria-label]="'pages.ontology.list.actionBubble.delete' | translate"
        (click)="$event.stopPropagation(); askToDeleteListNode()">
        <mat-icon>delete</mat-icon>
      </button>
    </div>
  </div>`,
  animations: [
    // https://www.kdechant.com/blog/angular-animations-fade-in-and-fade-out
    trigger('simpleFadeAnimation', [
      state('in', style({ opacity: 1 })),
      transition(':enter', [style({ opacity: 0 }), animate(150)]),
      transition(':leave', animate(150, style({ opacity: 0 }))),
    ]),
  ],
  styleUrls: ['./action-bubble.component.css'],
  imports: [MatButton, MatIcon, MatTooltip, TranslatePipe],
})
export class ActionBubbleComponent implements OnInit {
  @Input({ required: true }) position!: number;
  @Input({ required: true }) length!: number;
  @Input({ required: true }) node!: ListNode;
  @Input({ required: true }) parentNodeIri!: string;

  protected readonly _translate = inject(TranslateService);
  private readonly _notification = inject(NotificationService);
  private readonly _destroyRef = inject(DestroyRef);

  /** Whether no resource uses the node or a node under it; unknown until the API answers, or if it cannot. */
  readonly canDelete = signal<boolean | undefined>(undefined);

  constructor(
    private readonly _dialog: DialogService,
    private readonly _matDialog: MatDialog,
    private readonly _listItemService: ListItemService,
    private readonly _listApiService: ListApiService,
    private readonly _localizationService: LocalizationService
  ) {}

  ngOnInit() {
    timer(CHECK_DELAY_MS)
      .pipe(
        switchMap(() => this._listApiService.canDelete(this.node.id)),
        catchError(() => of(undefined)),
        takeUntilDestroyed(this._destroyRef)
      )
      .subscribe(response => this.canDelete.set(response?.canDeleteList));
  }

  askToDeleteListNode() {
    // The button stays clickable while disabled, for its tooltip.
    if (this.canDelete() === false) return;
    const label = pickPreferredLanguageString(this.node.labels, this._localizationService.currentLanguage);
    this._dialog
      .afterConfirmation(this._translate.instant('pages.ontology.list.actionBubble.deleteNode'), label)
      .pipe(
        switchMap(() => this._listApiService.deleteListNode(this.node.id)),
        // The API names the node by its IRI; the user knows it by its label.
        catchError(error => {
          if (!isListNodeInUseRefusal(error)) throw error;
          this._notification.openSnackBar(
            this._translate.instant('pages.dataModels.cannotDeleteInUse', { value: label }),
            'error'
          );
          return EMPTY;
        })
      )
      .subscribe(() => {
        this._listItemService.onUpdate$.next();
      });
  }

  askToInsertNode() {
    this._matDialog
      .open<CreateListItemDialogComponent, CreateListItemDialogProps, boolean>(CreateListItemDialogComponent, {
        ...DIALOG_LARGE,
        data: {
          nodeIri: this.node.id,
          projectIri: this._listItemService.projectInfos.projectIri,
          parentIri: this.parentNodeIri,
          position: this.position,
        },
      })
      .afterClosed()
      .pipe(filter(response => response === true))
      .subscribe(() => {
        this._listItemService.onUpdate$.next();
      });
  }

  askToEditNode() {
    this._matDialog
      .open<EditListItemDialogComponent, EditListItemDialogProps, boolean>(
        EditListItemDialogComponent,
        DspDialogConfig.dialogDrawerConfig(
          {
            nodeIri: this.node.id,
            projectIri: this._listItemService.projectInfos.projectIri,
            formData: {
              labels: this.node.labels as MultiLanguages,
              comments: this.node.comments as MultiLanguages,
            },
          },
          true
        )
      )
      .afterClosed()
      .pipe(filter(response => response === true))
      .subscribe(() => {
        this._listItemService.onUpdate$.next();
      });
  }

  repositionNode(direction: 'up' | 'down') {
    this._listApiService
      .repositionChildNode(this.node.id, {
        parentNodeIri: this.parentNodeIri,
        position: direction === 'up' ? this.position - 1 : this.position + 1,
      })
      .subscribe(() => {
        this._listItemService.onUpdate$.next();
      });
  }
}
