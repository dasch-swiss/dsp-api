import { AsyncPipe } from '@angular/common';
import { Component, Input } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { Router } from '@angular/router';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { DspDialogConfig, RouteConstants } from '@dasch-swiss/vre/core/config';
import { AuthService, UserService } from '@dasch-swiss/vre/core/session';
import {
  EditPasswordDialogComponent,
  EditPasswordDialogProps,
  EditUserDialogComponent,
  EditUserDialogProps,
} from '@dasch-swiss/vre/pages/user-settings/user';
import { UserPermissions } from '@dasch-swiss/vre/shared/app-common';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { switchMap } from 'rxjs';
import { ManageProjectMembershipDialogComponent } from '../manage-project-membership-dialog.component';
import { UsersTabService } from '../users-tab.service';

@Component({
  selector: 'app-users-list-row-menu',
  template: `
    @if (isSysAdmin$ | async) {
      <button mat-icon-button [matMenuTriggerFor]="projectUserMenu" data-cy="user-menu">
        <mat-icon>more_horiz</mat-icon>
      </button>
    }

    <mat-menu #projectUserMenu="matMenu" xPosition="before">
      @if (user.status) {
        <button mat-menu-item (click)="editUser(user)">Edit user</button>
        <button mat-menu-item (click)="openEditPasswordDialog(user)">Change user's password</button>
        <button mat-menu-item (click)="openManageProjectMembershipDialog(user)">Manage project membership</button>
        <button mat-menu-item (click)="askToUpdateSystemAdminMembership(user, !isSystemAdmin)">
          <mat-icon>verified_user</mat-icon>
          {{ isSystemAdmin ? 'Remove' : 'Add' }} as system admin
        </button>
        <button mat-menu-item (click)="askToDeactivateUser(user.username, user.id)">
          <mat-icon>warning</mat-icon>
          Suspend user
        </button>
      }

      @if (!user.status) {
        <button mat-menu-item (click)="askToActivateUser(user.username, user.id)">Reactivate user</button>
      }
    </mat-menu>
  `,
  imports: [AsyncPipe, MatIcon, MatIconButton, MatMenu, MatMenuItem, MatMenuTrigger],
})
export class UsersListRowMenuComponent {
  @Input({ required: true }) user!: ReadUser;

  isSysAdmin$ = this._userService.isSysAdmin$;
  user$ = this._userService.user$;

  constructor(
    private readonly _authService: AuthService,
    private readonly _matDialog: MatDialog,
    private readonly _router: Router,
    private readonly _userService: UserService,
    private readonly _dialog: DialogService,
    private readonly _userApiService: UserApiService,
    private readonly _usersTabService: UsersTabService
  ) {}

  get isSystemAdmin(): boolean {
    return UserPermissions.hasSysAdminRights(this.user);
  }

  askToUpdateSystemAdminMembership(user: ReadUser, systemAdmin: boolean): void {
    this._dialog
      .afterConfirmation(
        `Do you want to have user ${user.username} ${systemAdmin ? 'added' : 'removed'} as system admin?`
      )
      .pipe(switchMap(() => this._userApiService.updateSystemAdminMembership(user.id, systemAdmin)))
      .subscribe(() => {
        if (user.id === this._userService.currentUser?.id) {
          this._userService.reloadUser().subscribe(() => this._router.navigate([RouteConstants.home]));
        } else {
          this._reloadUserList();
        }
      });
  }

  askToActivateUser(username: string, id: string) {
    this._dialog.afterConfirmation(`Do you want to reactivate user ${username}?`).subscribe(() => {
      this.activateUser(id);
    });
  }

  askToDeactivateUser(username: string, id: string) {
    this._dialog.afterConfirmation(`Do you want to suspend user ${username}?`).subscribe(() => {
      this.deactivateUser(id);
    });
  }

  editUser(user: ReadUser) {
    // Determine ownership from identity, not the entry point — a sysadmin
    // can land here while editing their own record, in which case the
    // dialog must behave as self-edit (no language picker, no `lang` submit).
    const isOwnAccount = user.username === this._userService.currentUser?.username;
    this._matDialog
      .open<EditUserDialogComponent, EditUserDialogProps, boolean>(
        EditUserDialogComponent,
        DspDialogConfig.dialogDrawerConfig({ user, isOwnAccount }, true)
      )
      .afterClosed()
      .subscribe(success => {
        if (success) {
          this._reloadUserList();
        }
      });
  }

  openEditPasswordDialog(user: ReadUser) {
    this._matDialog
      .open<EditPasswordDialogComponent, EditPasswordDialogProps, boolean>(
        EditPasswordDialogComponent,
        DspDialogConfig.dialogDrawerConfig({ user }, true)
      )
      .afterClosed()
      .subscribe(success => {
        if (success) {
          this._reloadUserList();
        }
      });
  }

  openManageProjectMembershipDialog(user: ReadUser): void {
    this._matDialog.open(ManageProjectMembershipDialogComponent, DspDialogConfig.dialogDrawerConfig({ user }, true));
  }

  private deactivateUser(userIri: string) {
    this._userApiService.delete(userIri).subscribe(() => {
      if (userIri === this._userService.currentUser?.id) {
        this._router.navigate([RouteConstants.home]).then(() => this._authService.logout());
      } else {
        this._reloadUserList();
      }
    });
  }

  private activateUser(userIri: string) {
    this._userApiService.updateStatus(userIri, true).subscribe(_response => {
      this._reloadUserList();
    });
  }

  private _reloadUserList() {
    this._usersTabService.reloadUsers();
  }
}
