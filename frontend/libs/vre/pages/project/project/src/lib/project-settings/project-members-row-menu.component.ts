import { AsyncPipe } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { Router } from '@angular/router';
import { PermissionsData, ReadProject, ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { DspDialogConfig, RouteConstants } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import {
  EditPasswordDialogComponent,
  EditUserDialogComponent,
  EditUserDialogProps,
} from '@dasch-swiss/vre/pages/user-settings/user';
import { UserPermissions } from '@dasch-swiss/vre/shared/app-common';
import { ProjectService } from '@dasch-swiss/vre/shared/app-helper-services';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { switchMap } from 'rxjs';
import { CollaborationPageService } from './collaboration/collaboration-page.service';

@Component({
  selector: 'app-project-members-row-menu',
  template: `
    <button mat-icon-button [matMenuTriggerFor]="projectUserMenu" data-cy="user-menu">
      <mat-icon>more_horiz</mat-icon>
    </button>

    <mat-menu #projectUserMenu="matMenu" xPosition="before" class="menu">
      @if (!isProjectAdmin(user.permissions)) {
        <button mat-menu-item (click)="addProjectAdminMembership()">
          {{ 'pages.project.collaboration.addAsProjectAdmin' | translate }}
        </button>
      }
      @if (isProjectAdmin(user.permissions)) {
        <button mat-menu-item (click)="removeProjectAdminMembership()">
          {{ 'pages.project.collaboration.removeAsProjectAdmin' | translate }}
        </button>
      }
      @if (isSysAdmin$ | async) {
        <button mat-menu-item (click)="editUser(user)">
          {{ 'pages.project.collaboration.editMember' | translate }}
        </button>
        <button mat-menu-item (click)="openEditPasswordDialog(user)">
          {{ 'pages.project.collaboration.changeMemberPassword' | translate }}
        </button>
      }
      <button mat-menu-item (click)="askToRemoveFromProject(user)" data-cy="remove-member-button">
        {{ 'pages.project.collaboration.removeMemberFromProject' | translate }}
      </button>
    </mat-menu>
  `,
  imports: [AsyncPipe, MatIcon, MatIconButton, MatMenu, MatMenuItem, MatMenuTrigger, TranslatePipe],
})
export class ProjectMembersRowMenuComponent {
  @Input({ required: true }) user!: ReadUser;
  @Input({ required: true }) project!: ReadProject;
  @Output() refreshParent = new EventEmitter<void>();

  isSysAdmin$ = this._userService.isSysAdmin$;

  constructor(
    private readonly _adminApiService: AdminAPIApiService,
    private readonly _collaborationPageService: CollaborationPageService,
    private readonly _dialog: DialogService,
    private readonly _matDialog: MatDialog,
    private readonly _router: Router,
    private readonly _userApiService: UserApiService,
    private readonly _userService: UserService,
    private readonly _translateService: TranslateService
  ) {}

  isProjectAdmin(permissions: PermissionsData): boolean {
    if (!permissions.groupsPerProject) {
      return false;
    }

    return ProjectService.IsMemberOfProjectAdminGroup(permissions.groupsPerProject, this.project?.id || '');
  }

  removeProjectAdminMembership(): void {
    const id = this.user.id;
    const currentUser = this._userService.currentUser;
    if (!currentUser) return;

    this._userApiService.removeFromProjectMembership(id, this.project.id, true).subscribe(response => {
      if (currentUser.id !== response.user.id) {
        this._refresh();
      } else {
        this._userService.reloadUser().subscribe(() => {
          if (UserPermissions.hasSysAdminRights(currentUser)) {
            this._refresh();
          } else {
            this._router
              .navigateByUrl(RouteConstants.refreshRelative, {
                skipLocationChange: true,
              })
              .then(() =>
                this._router.navigate([RouteConstants.projectRelative, ProjectService.IriToUuid(this.project.id)])
              );
          }
        });
      }
    });
  }

  addProjectAdminMembership(): void {
    const id = this.user.id;
    const currentUser = this._userService.currentUser;
    if (!currentUser) return;

    // false: user isn't project admin yet --> add admin rights
    this._userApiService.addToProjectMembership(id, this.project.id, true).subscribe(response => {
      if (currentUser.username !== response.user.username) {
        this._refresh();
      } else {
        this._userService.reloadUser().subscribe(() => {
          this._refresh();
        });
      }
    });
  }

  editUser(user: ReadUser) {
    // Determine ownership from identity — a project admin can edit their
    // own record here, in which case the dialog must behave as self-edit
    // (no language picker, no `lang` submit).
    const isOwnAccount = user.username === this._userService.currentUser?.username;
    this._matDialog
      .open<EditUserDialogComponent, EditUserDialogProps, boolean>(
        EditUserDialogComponent,
        DspDialogConfig.dialogDrawerConfig<EditUserDialogProps>({ user, isOwnAccount }, true)
      )
      .afterClosed()
      .subscribe(success => {
        if (success) {
          this._refresh();
        }
      });
  }

  openEditPasswordDialog(user: ReadUser) {
    this._matDialog.open(EditPasswordDialogComponent, DspDialogConfig.dialogDrawerConfig({ user }, true));
  }

  askToRemoveFromProject(user: ReadUser) {
    this._dialog
      .afterConfirmation(this._translateService.instant('pages.project.collaboration.confirmRemoveMember'))
      .pipe(
        switchMap(() =>
          this._adminApiService.deleteAdminUsersIriUseririProjectMembershipsProjectiri(user.id, this.project.id)
        )
      )
      .subscribe(() => {
        if (user.id === this._userService.currentUser?.id) {
          this._userService.reloadUser().subscribe(() => this._router.navigate([RouteConstants.home]));
        } else {
          this._refresh();
        }
      });
  }

  private _refresh() {
    this._collaborationPageService.reloadProjectMembers();
  }
}
