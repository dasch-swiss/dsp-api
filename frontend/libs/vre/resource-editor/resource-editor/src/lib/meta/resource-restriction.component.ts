import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { TranslatePipe } from '@ngx-translate/core';
import { AlertInfoComponent } from '../header/alert-info.component';

@Component({
  selector: 'app-resource-restriction',
  template: ` @if (showRestrictedMessage) {
    <app-alert-info>
      <p class="message">
        {{ 'resourceEditor.restricted' | translate }}
      </p>
      <button
        mat-icon-button
        class="close"
        data-cy="close-restricted-button"
        [attr.aria-label]="'ui.common.actions.close' | translate"
        (click)="showRestrictedMessage = false">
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
  imports: [MatButtonModule, MatIconModule, TranslatePipe, AlertInfoComponent],
})
export class ResourceRestrictionComponent {
  showRestrictedMessage = true;
}
