import { Component, inject } from '@angular/core';
import { MatIcon } from '@angular/material/icon';
import { MatTabLink, MatTabNav, MatTabNavPanel } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AppConfigService, RouteConstants } from '@dasch-swiss/vre/core/config';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';
import { ProfileComponent } from './profile/profile.component';

@Component({
  selector: 'app-user',
  template: `
    <app-centered-layout>
      <app-profile />

      <nav
        mat-tab-nav-bar
        mat-stretch-tabs="false"
        mat-align-tabs="start"
        animationDuration="0ms"
        [tabPanel]="tabPanel">
        <a
          mat-tab-link
          [routerLink]="['/', MY_PROFILE, 'account']"
          routerLinkActive="active-link"
          #accountLink="routerLinkActive"
          [active]="accountLink.isActive">
          <mat-icon class="tab-icon">settings</mat-icon>
          {{ 'pages.userSettings.navigation.myAccount' | translate }}
        </a>
        <a
          mat-tab-link
          [routerLink]="['/', MY_PROFILE, PROJECTS]"
          routerLinkActive="active-link"
          #projectsLink="routerLinkActive"
          [active]="projectsLink.isActive">
          <mat-icon class="tab-icon">assignment</mat-icon>
          {{ 'pages.userSettings.navigation.myProjects' | translate }}
        </a>
        @if (allowEduIdLogin) {
          <a
            mat-tab-link
            [routerLink]="['/', MY_PROFILE, EDU_ID]"
            routerLinkActive="active-link"
            #eduIdLink="routerLinkActive"
            [active]="eduIdLink.isActive">
            <mat-icon class="tab-icon">badge</mat-icon>
            {{ 'pages.userSettings.navigation.eduId' | translate }}
          </a>
        }
      </nav>

      <mat-tab-nav-panel #tabPanel></mat-tab-nav-panel>
      <router-outlet></router-outlet>
    </app-centered-layout>
  `,
  styles: [
    `
      .active-link {
        border-bottom: 2px solid #336790;
        font-weight: 500;
      }
    `,
  ],
  imports: [
    CenteredLayoutComponent,
    ProfileComponent,
    MatTabNav,
    MatTabLink,
    RouterLink,
    RouterLinkActive,
    MatIcon,
    TranslatePipe,
    MatTabNavPanel,
    RouterOutlet,
  ],
})
export class UserComponent {
  MY_PROFILE = RouteConstants.myProfile;
  PROJECTS = RouteConstants.projects;
  EDU_ID = RouteConstants.eduId;
  readonly allowEduIdLogin = inject(AppConfigService).dspFeatureFlagsConfig.allowEduIdLogin;
}
