import { AsyncPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { MatIcon } from '@angular/material/icon';
import { MatListItem, MatListItemIcon, MatListItemTitle, MatNavList } from '@angular/material/list';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { MenuItem } from '@dasch-swiss/vre/pages/user-settings/user';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslateService } from '@ngx-translate/core';

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  selector: 'app-settings-page',
  template: `
    <app-centered-layout>
      <div style="display: flex; gap: 24px; align-items: flex-start; width: 100%">
        <mat-nav-list style="min-width: 200px; padding: 0">
          @for (link of navigation; track trackByFn($index, link)) {
            @if (!link.sysAdminOnly || (isSysAdmin$ | async)) {
              <a
                mat-list-item
                [attr.data-cy]="link.dataCy"
                [routerLink]="link.route"
                routerLinkActive
                ariaCurrentWhenActive="page"
                #rla="routerLinkActive"
                [activated]="rla.isActive">
                <mat-icon matListItemIcon>{{ link.icon }}</mat-icon>
                <span matListItemTitle>{{ link.label }}</span>
              </a>
            }
          }
        </mat-nav-list>
        <div style="flex: 1; min-width: 0">
          <router-outlet />
        </div>
      </div>
    </app-centered-layout>
  `,
  imports: [
    AsyncPipe,
    CenteredLayoutComponent,
    MatIcon,
    MatListItem,
    MatListItemIcon,
    MatListItemTitle,
    MatNavList,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
})
export class SettingsPageComponent {
  private _translateService = inject(TranslateService);

  readonly isSysAdmin$ = inject(UserService).isSysAdmin$;

  navigation: (MenuItem & { sysAdminOnly?: boolean; dataCy?: string })[] = [
    {
      label: this._translateService.instant('ui.common.fields.description'),
      route: RouteConstants.edit,
      icon: 'edit_square',
    },
    {
      label: this._translateService.instant('pages.project.resourceMetadata.tab'),
      route: RouteConstants.resourceMetadata,
      icon: 'code_blocks',
    },
    {
      label: this._translateService.instant('pages.project.settingsPage.image'),
      route: RouteConstants.imageSettings,
      icon: 'branding_watermark',
    },
    {
      label: this._translateService.instant('pages.project.legalSettings.tab'),
      route: RouteConstants.legalSettings,
      icon: 'gavel',
    },
    {
      label: this._translateService.instant('ui.common.entities.members'),
      route: RouteConstants.collaboration,
      icon: 'group',
    },
    {
      label: this._translateService.instant('pages.project.viewRestrictions.tab'),
      route: RouteConstants.viewRestrictions,
      icon: 'visibility_off',
    },
    {
      label: this._translateService.instant('pages.project.resourceDescriptions.tab'),
      route: RouteConstants.resourceDescriptions,
      icon: 'description',
      sysAdminOnly: true,
      dataCy: 'settings-nav-resource-descriptions',
    },
  ];

  trackByFn = (index: number, item: MenuItem) => `${index}-${item.route}`;
}
