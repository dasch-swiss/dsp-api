import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { TranslatePipe } from '@ngx-translate/core';
import { AlertInfoComponent } from '../header/alert-info.component';
import { getFileValue } from '../representation/get-file-value';
import { hasRestrictedValue } from './has-restricted-value';

@Component({
  selector: 'app-resource-restriction',
  template: ` @if (isRestricted() && showRestrictedMessage()) {
    <app-alert-info>
      <p class="message">
        {{ 'resourceEditor.restrictedContent' | translate }}
      </p>
      <button
        mat-icon-button
        class="close"
        data-cy="close-restricted-button"
        [attr.aria-label]="'ui.common.actions.close' | translate"
        (click)="showRestrictedMessage.set(false)">
        <mat-icon>clear</mat-icon>
      </button>
    </app-alert-info>
  }`,
  styles: [
    `
      .message {
        flex: 1;
        margin: 0;
      }

      .close {
        flex-shrink: 0;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatIconModule, TranslatePipe, AlertInfoComponent],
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
