import { AsyncPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, OnInit } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatFormField } from '@angular/material/form-field';
import { MatOption, MatSelect } from '@angular/material/select';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { AdminAPIApiService, Group } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { TranslatePipe } from '@ngx-translate/core';
import { concat, finalize } from 'rxjs';
import { CollaborationPageService } from '../collaboration-page.service';

@Component({
  selector: 'app-select-group',
  template: `
    @if (groups$ | async; as groups) {
      @if (groups.length > 0) {
        <mat-form-field>
          <mat-select
            [placeholder]="'pages.project.collaboration.permissionGroup' | translate"
            [formControl]="groupCtrl"
            multiple
            (selectionChange)="updateGroupsMembership(groups, $event.value)">
            @for (group of groups; track group) {
              <mat-option [value]="group.id" [disabled]="!user.status">
                {{ group.name }}
              </mat-option>
            }
          </mat-select>
        </mat-form-field>
      }
      @if (groups.length === 0) {
        <div class="center">{{ 'pages.project.collaboration.noGroupDefined' | translate }}</div>
      }
    }
  `,
  styles: [
    `
      :host ::ng-deep .mat-mdc-form-field-subscript-wrapper {
        display: none !important;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AsyncPipe, MatFormField, MatSelect, MatOption, ReactiveFormsModule, TranslatePipe],
})
export class SelectGroupComponent implements OnInit {
  @Input({ required: true }) projectId!: string;
  @Input({ required: true }) user!: ReadUser;

  groups$ = this._collaborationPageService.groups$;
  groupCtrl!: FormControl<string[] | null>;

  private _selectedGroupIds: string[] = [];

  constructor(
    private readonly _adminApiService: AdminAPIApiService,
    private readonly _collaborationPageService: CollaborationPageService
  ) {}

  ngOnInit() {
    this._selectedGroupIds = this.user.permissions?.groupsPerProject?.[this.projectId] ?? [];
    this.groupCtrl = new FormControl<string[]>(this._selectedGroupIds);
  }

  updateGroupsMembership(projectGroups: Group[], selectedGroupIds: string[]): void {
    const previousGroupIds = this._selectedGroupIds;
    this._selectedGroupIds = selectedGroupIds;

    const changes = projectGroups
      .map(group => group.id)
      .filter(groupId => previousGroupIds.includes(groupId) !== selectedGroupIds.includes(groupId))
      .map(groupId =>
        selectedGroupIds.includes(groupId)
          ? this._adminApiService.postAdminUsersIriUseririGroupMembershipsGroupiri(this.user.id, groupId)
          : this._adminApiService.deleteAdminUsersIriUseririGroupMembershipsGroupiri(this.user.id, groupId)
      );

    concat(...changes)
      .pipe(finalize(() => this._collaborationPageService.reloadProjectMembers()))
      .subscribe();
  }
}
