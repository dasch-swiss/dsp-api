import { Component, Input } from '@angular/core';
import { MatChip, MatChipAvatar, MatChipSet } from '@angular/material/chips';
import { MatIcon } from '@angular/material/icon';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { UserPermissions } from '@dasch-swiss/vre/shared/app-common';
import { TranslatePipe } from '@ngx-translate/core';
import { UserDescriptionComponent } from './user-description.component';
import { UsersListRowMenuComponent } from './users-list-row-menu.component';

@Component({
  selector: 'app-users-list-row',
  template: `<span style="display: flex">
    <app-user-description [user]="user" style="flex: 1" />

    @if (isSystemAdmin) {
      <mat-chip-set style="padding: 0 16px">
        <mat-chip [disableRipple]="true">
          <mat-icon matChipAvatar style="color: #856404">verified_user</mat-icon>
          {{ 'pages.userSettings.profile.systemAdmin' | translate }}
        </mat-chip>
      </mat-chip-set>
    }

    <app-users-list-row-menu [user]="user" />
  </span>`,
  styles: [
    `
      :host {
        display: block;
        padding: 16px;
      }

      :host:hover {
        background: #d6e0e8;
      }
    `,
  ],
  imports: [
    MatChip,
    MatChipAvatar,
    MatChipSet,
    MatIcon,
    TranslatePipe,
    UserDescriptionComponent,
    UsersListRowMenuComponent,
  ],
})
export class UsersListRowComponent {
  @Input({ required: true }) user!: ReadUser;

  get isSystemAdmin(): boolean {
    return UserPermissions.hasSysAdminRights(this.user);
  }
}
