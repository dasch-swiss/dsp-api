import { AsyncPipe } from '@angular/common';
import { Component, Input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { MatOption } from '@angular/material/core';
import { MatError, MatFormField, MatLabel, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatSelect } from '@angular/material/select';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { ProjectPageService } from '@dasch-swiss/vre/pages/project/project';
import { LocalizationService, SortingHelper } from '@dasch-swiss/vre/shared/app-helper-services';
import { StringifyStringLiteralPipe } from '@dasch-swiss/vre/ui/string-literal';
import { HumanReadableErrorPipe } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';
import { combineLatest, map, switchMap } from 'rxjs';
import { PropertyForm } from './property-form.type';

@Component({
  selector: 'app-gui-attr-list',
  template: `
    <mat-form-field class="large-field">
      <span matPrefix> <mat-icon>tune</mat-icon>&nbsp; </span>
      <mat-label>{{ 'pages.ontology.propertyForm.selectList' | translate }}</mat-label>
      <mat-select [formControl]="control">
        @for (list of lists$ | async; track list) {
          <mat-option [value]="list.id">
            {{ list.labels | appStringifyStringLiteral }}
          </mat-option>
        }
      </mat-select>
      @if (control.invalid && control.touched && control.errors; as errors) {
        <mat-error>
          {{ errors[0] | humanReadableError }}
        </mat-error>
      }
    </mat-form-field>
  `,
  styles: ['.large-field {width: 100%}'],
  imports: [
    AsyncPipe,
    HumanReadableErrorPipe,
    MatError,
    MatFormField,
    MatIcon,
    MatLabel,
    MatOption,
    MatPrefix,
    MatSelect,
    ReactiveFormsModule,
    StringifyStringLiteralPipe,
    TranslatePipe,
  ],
})
export class GuiAttrListComponent {
  @Input({ required: true }) control!: PropertyForm['controls']['guiAttr'];
  /** The project's vocabularies, alphabetically by their label in the viewer's language. */
  lists$ = combineLatest([
    this._projectPageService.currentProject$.pipe(
      switchMap(project => this._listApiService.listInProject(project.id)),
      map(response => response.lists)
    ),
    this._localizationService.currentLanguage$,
  ]).pipe(map(([lists, lang]) => SortingHelper.sortVocabularies(lists, lang)));

  constructor(
    private readonly _projectPageService: ProjectPageService,
    private readonly _listApiService: ListApiService,
    private readonly _localizationService: LocalizationService
  ) {}
}
