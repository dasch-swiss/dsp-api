import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { TranslatePipe } from '@ngx-translate/core';

/**
 * Tells the user that DSP is being updated while at least one request waits to be resent.
 *
 * The `role="status"` container is always rendered and only its text comes and goes: screen readers often do not
 * announce a live region that is inserted together with its text.
 *
 * It sits `--app-bottom-inset` above the bottom of the page, which the app keeps at the height of the notice fixed
 * across the bottom of the page (maintenance and release notes), so the banner does not cover that notice.
 */
@Component({
  selector: 'app-update-banner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="update-banner" role="status" data-cy="update-banner">
      @if (visible()) {
        <p class="message mat-body-strong">{{ 'ui.updateBanner.message' | translate }}</p>
      }
    </div>
  `,
  styles: [
    `
      .update-banner {
        position: fixed;
        left: 16px;
        bottom: calc(16px + var(--app-bottom-inset, 0px));
        z-index: 1001;
        max-width: calc(100vw - 32px);
        pointer-events: none;
      }

      .message {
        margin: 0;
        padding: 12px 16px;
        border-radius: 4px;
        background: #323232;
        color: #fff;
        box-shadow: 0 3px 5px rgba(0, 0, 0, 0.2);
      }
    `,
  ],
  imports: [TranslatePipe],
})
export class UpdateBannerComponent {
  private readonly _retryStatus = inject(UpdateRetryStatusService);

  readonly visible = computed(() => this._retryStatus.activeRetries() > 0);
}
