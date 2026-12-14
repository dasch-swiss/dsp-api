import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { TranslatePipe } from '@ngx-translate/core';
import { AlertInfoComponent } from '../header/alert-info.component';
import { getFileValue } from '../representation/get-file-value';
import { hasRestrictedValue } from './has-restricted-value';

@Component({
  selector: 'app-resource-restriction',
  template: ` @if (isRestricted() && showRestrictedMessage()) {
    <div>
      <app-alert-info>
        <p>
          {{ 'resourceEditor.restrictedContent' | translate }}
        </p>
        <mat-icon class="close" data-cy="close-restricted-button" (click)="showRestrictedMessage.set(false)"
          >clear
        </mat-icon>
      </app-alert-info>
    </div>
  }`,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule, TranslatePipe, AlertInfoComponent],
})
export class ResourceRestrictionComponent {
  readonly resource = input.required<ReadResource>();
  /** The resource whose file the page shows, when it is not the resource itself: a region's image, a segment's media, a compound's current page. */
  readonly mediaResource = input<ReadResource | null>(null);

  readonly showRestrictedMessage = signal(true);
  readonly isRestricted = computed(() => {
    const mediaResource = this.mediaResource();
    const mediaFile = mediaResource ? getFileValue(mediaResource) : null;
    return hasRestrictedValue(this.resource()) || mediaFile?.userHasPermission === 'RV';
  });
}
