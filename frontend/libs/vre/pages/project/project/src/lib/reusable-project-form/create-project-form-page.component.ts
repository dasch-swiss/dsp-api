import { Location } from '@angular/common';
import { Component } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { ActivatedRoute, Router } from '@angular/router';
import { ProjectApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { ProjectService } from '@dasch-swiss/vre/shared/app-helper-services';
import { LoadingButtonDirective } from '@dasch-swiss/vre/ui/progress-indicator';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe } from '@ngx-translate/core';
import { EMPTY, finalize, Observable, switchMap } from 'rxjs';
import { ProjectForm } from './project-form.type';
import { ReusableProjectFormComponent } from './reusable-project-form.component';

@Component({
  selector: 'app-create-project-form-page',
  template: `
    <app-centered-layout>
      <app-reusable-project-form
        [formData]="{
          shortcode: '',
          shortname: '',
          longname: '',
          description: [],
          keywords: [],
        }"
        (afterFormInit)="form = $event" />

      <div style="display: flex; justify-content: space-between">
        <button color="primary" mat-button type="reset" (click)="goBack()">
          {{ 'ui.common.actions.cancel' | translate }}
        </button>

        <button
          mat-raised-button
          type="submit"
          color="primary"
          [disabled]="!form || !form.valid"
          (click)="submitForm()"
          appLoadingButton
          data-cy="submit-button"
          [isLoading]="loading">
          {{ 'ui.common.actions.submit' | translate }}
        </button>
      </div>
    </app-centered-layout>
  `,
  imports: [MatButton, TranslatePipe, LoadingButtonDirective, CenteredLayoutComponent, ReusableProjectFormComponent],
})
export class CreateProjectFormPageComponent {
  form!: ProjectForm;
  loading = false;

  constructor(
    private readonly _adminApiService: AdminAPIApiService,
    private readonly _location: Location,
    private readonly _projectApiService: ProjectApiService,
    private readonly _route: ActivatedRoute,
    private readonly _router: Router,
    private readonly _userService: UserService
  ) {}

  submitForm() {
    this.loading = true;
    this._projectApiService
      .create({
        shortcode: this.form.getRawValue().shortcode,
        shortname: this.form.getRawValue().shortname,
        longname: this.form.getRawValue().longname,
        description: this.form.getRawValue().description,
        keywords: this.form.getRawValue().keywords,
        selfjoin: true,
      })
      .pipe(
        switchMap(({ project }) =>
          this._joinIfRequested(project.id).pipe(
            finalize(() =>
              this._router.navigate([RouteConstants.projectRelative, ProjectService.IriToUuid(project.id)])
            )
          )
        ),
        finalize(() => {
          this.loading = false;
        })
      )
      .subscribe();
  }

  goBack() {
    this._location.back();
  }

  private _joinIfRequested(projectIri: string): Observable<unknown> {
    if (!this._route.snapshot.queryParams[RouteConstants.assignCurrentUser]) {
      return EMPTY;
    }

    return this._adminApiService
      .postAdminUsersIriUseririProjectMembershipsProjectiri(this._userService.currentUser!.id, projectIri)
      .pipe(switchMap(() => this._userService.reloadUser()));
  }
}
