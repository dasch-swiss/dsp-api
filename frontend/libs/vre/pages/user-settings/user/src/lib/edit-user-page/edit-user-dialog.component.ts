import { Component, Inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogClose,
  MatDialogContent,
  MatDialogRef,
} from '@angular/material/dialog';
import { ReadUser, UpdateUserRequest } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { UserForm, UserFormComponent } from '@dasch-swiss/vre/shared/app-common-to-move';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { DialogHeaderComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { of, switchMap } from 'rxjs';

export interface EditUserDialogProps {
  user: ReadUser;
  isOwnAccount: boolean;
}

@Component({
  selector: 'app-edit-user-dialog',
  template: `
    <app-dialog-header
      [title]="
        data.isOwnAccount
          ? ('pages.userSettings.editUserDialog.editMyProfile' | translate)
          : ('pages.userSettings.editUserDialog.editUser' | translate)
      " />
    @if (data.user; as user) {
      <div mat-dialog-content>
        <app-user-form [data]="user" [showLanguage]="!data.isOwnAccount" (afterFormInit)="afterFormInit($event)" />
      </div>
    }

    <div mat-dialog-actions align="end">
      <button color="primary" mat-button mat-dialog-close>{{ 'ui.common.actions.cancel' | translate }}</button>
      <button mat-raised-button color="primary" (click)="updateUser()">
        {{ 'ui.common.actions.update' | translate }}
      </button>
    </div>
  `,
  imports: [
    DialogHeaderComponent,
    TranslatePipe,
    MatDialogContent,
    UserFormComponent,
    MatDialogActions,
    MatButton,
    MatDialogClose,
  ],
})
export class EditUserDialogComponent {
  form!: UserForm;

  constructor(
    private readonly _dialogRef: MatDialogRef<EditUserDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public readonly data: EditUserDialogProps,
    private readonly _notification: NotificationService,
    private readonly _translateService: TranslateService,
    private readonly _userApiService: UserApiService,
    private readonly _userService: UserService
  ) {}

  afterFormInit(form: UserForm) {
    this.form = form;
    this.form.controls.username.disable();
    this.form.controls.email.disable();
  }

  protected updateUser(): void {
    const userUpdate: UpdateUserRequest = {
      familyName: this.form.controls.familyName.value,
      givenName: this.form.controls.givenName.value,
    };
    // Only admins editing someone else can change another user's language here.
    // Self-edit users change their own UI language via the header LanguageSwitcherComponent,
    // so omit `lang` entirely to avoid overwriting a value the switcher just persisted.
    if (!this.data.isOwnAccount) {
      userUpdate.lang = this.form.controls.lang.value;
    }

    this._userApiService
      .updateBasicInformation(this.data.user.id, userUpdate)
      .pipe(switchMap(response => (this.data.isOwnAccount ? this._userService.reloadUser() : of(response.user))))
      .subscribe(() => {
        this._dialogRef.close(true);
        this._notification.openSnackBar(this._translateService.instant('pages.userSettings.userForm.updateSuccess'));
      });
  }
}
