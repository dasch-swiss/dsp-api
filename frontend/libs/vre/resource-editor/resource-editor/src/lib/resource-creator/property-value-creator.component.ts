import { AsyncPipe, NgClass, NgTemplateOutlet } from '@angular/common';
import { Component, EventEmitter, Input, OnInit, Output, TemplateRef } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { AppError } from '@dasch-swiss/vre/core/error-handler';
import { PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { TranslatePipe } from '@ngx-translate/core';
import { Observable } from 'rxjs';
import { map, startWith } from 'rxjs/operators';
import { FormValueGroup } from '../properties/properties-display/property-value/form-value-array.type';
import { PropertyValueBasicCommentComponent } from '../properties/properties-display/property-value/property-value-basic-comment.component';
import { propertiesTypeMapping } from '../properties/properties-display/property-value/resource-payloads-mapping';

@Component({
  selector: 'app-property-value-creator',
  template: `
    @if (template) {
      <div class="value-row" [ngClass]="{ works: isValid$ | async }">
        <div style="flex: 1">
          <div class="compact-value-editor" data-cy="value-editor">
            <ng-container *ngTemplateOutlet="template; context: { item: formGroup.controls.item, autofocus }" />
          </div>
          @if (commentIsNotNull) {
            <app-property-value-basic-comment [control]="formGroup.controls.comment" />
          }
        </div>
        <div class="action-buttons">
          @if (canRemoveValue) {
            <button
              mat-icon-button
              type="button"
              color="primary"
              [matTooltip]="'resourceEditor.resourceCreator.propertyValueCreator.remove' | translate"
              (click)="removeValue.emit()">
              <mat-icon>delete</mat-icon>
            </button>
          }
          <button
            mat-icon-button
            type="button"
            color="primary"
            [hidden]="isHidden$ | async"
            (click)="toggleCommentValue()"
            [matTooltip]="
              commentIsNotNull
                ? ('resourceEditor.resourceCreator.propertyValueCreator.removeComment' | translate)
                : ('resourceEditor.resourceCreator.propertyValueCreator.addComment' | translate)
            ">
            <mat-icon>{{ commentIsNotNull ? 'speaker_notes_off' : 'add_comment' }}</mat-icon>
          </button>
        </div>
      </div>
    }
  `,
  styles: [
    `
      .value-row {
        display: flex;
        position: relative;
        /* The value editors no longer reserve an empty error line under each field (DEV-7611), so
           consecutive values of the same property need their own space between them. */
        margin-bottom: 8px;
      }
      .action-buttons {
        width: 140px;
        position: absolute;
        right: -140px;
      }
    `,
  ],
  imports: [
    NgClass,
    NgTemplateOutlet,
    AsyncPipe,
    PropertyValueBasicCommentComponent,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    TranslatePipe,
  ],
})
export class PropertyValueCreatorComponent implements OnInit {
  @Input({ required: true }) myProperty!: PropertyInfoValues;
  @Input({ required: true }) formGroup!: FormValueGroup;
  @Input({ required: true }) template!: TemplateRef<any>;
  @Input({ required: true }) canRemoveValue!: boolean;
  /** Offered to the editor template, which focuses its editor once it is ready. */
  @Input() autofocus = false;
  @Output() removeValue = new EventEmitter<void>();

  isValid$!: Observable<boolean>;
  isHidden$!: Observable<boolean>;

  get commentIsNotNull() {
    return this.formGroup.controls.comment.value !== null;
  }

  ngOnInit() {
    this.isValid$ = this.formGroup.controls.item.valueChanges.pipe(
      startWith(this.formGroup.controls.item.getRawValue()),
      map(change => {
        const mapping = propertiesTypeMapping.get(this.myProperty.propDef.objectType!);
        if (!mapping) {
          throw new AppError(
            `PropertyValueCreatorComponent: No mapping found for object type: ${this.myProperty.propDef.objectType}`
          );
        }
        return !mapping.isNullValue(change) && this.formGroup.controls.item.valid;
      })
    );

    this.isHidden$ = this.isValid$.pipe(map(value => !value));
  }

  toggleCommentValue() {
    this.formGroup.controls.comment.setValue(this.commentIsNotNull ? null : '');
  }
}
