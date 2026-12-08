import { ChangeDetectionStrategy, Component, DestroyRef, ErrorHandler, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatSlideToggle, MatSlideToggleChange } from '@angular/material/slide-toggle';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { TranslatePipe } from '@ngx-translate/core';
import { ProjectPageService } from '../../project-page.service';

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  selector: 'app-resource-descriptions-settings',
  templateUrl: './resource-descriptions-settings.component.html',
  styleUrls: ['./resource-descriptions-settings.component.css'],
  imports: [MatSlideToggle, TranslatePipe],
})
export class ResourceDescriptionsSettingsComponent implements OnInit {
  private readonly _adminApi = inject(AdminAPIApiService);
  private readonly _errorHandler = inject(ErrorHandler);
  private readonly _projectPage = inject(ProjectPageService);
  private readonly _destroyRef = inject(DestroyRef);

  private _projectIri = '';

  readonly state = signal<'loading' | 'error' | 'on' | 'off'>('loading');
  readonly saving = signal(false);

  ngOnInit() {
    this._projectPage.currentProject$.pipe(takeUntilDestroyed(this._destroyRef)).subscribe({
      next: project => {
        this._projectIri = project.id;
        this.state.set(project.resourceDescriptionsEnabled === true ? 'on' : 'off');
      },
      error: () => this.state.set('error'),
    });
  }

  onToggle(change: MatSlideToggleChange) {
    if (this.saving()) {
      return;
    }
    const next = change.checked;
    this.state.set(next ? 'on' : 'off');
    this.saving.set(true);

    this._adminApi
      .putAdminProjectsIriProjectiriResourceDescriptions(this._projectIri, { enabled: next })
      .pipe(takeUntilDestroyed(this._destroyRef))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this._projectPage.reloadProject();
        },
        error: error => {
          this.state.set(next ? 'off' : 'on');
          // The toggle flips itself on click; a binding that ends up unchanged would leave it flipped.
          change.source.checked = !next;
          this.saving.set(false);
          this._errorHandler.handleError(error);
        },
      });
  }
}
