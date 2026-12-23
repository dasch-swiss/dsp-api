import { Component, EventEmitter, inject, Input, Output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { DspDialogConfig } from '@dasch-swiss/vre/core/config';
import { from } from 'rxjs';
import { ResourceFetcherService } from '../representation/resource-fetcher.service';
import type { ResourceFetcherDialogComponent } from '../resource-fetcher-dialog.component';

@Component({
  selector: 'app-resource-explorer-button',
  template: `<button mat-icon-button class="explorer-button" [attr.aria-label]="ariaLabel" (click)="tryDialog()">
    <mat-icon>arrow_circle_right</mat-icon>
  </button>`,
  imports: [MatButtonModule, MatIconModule],
  // The offsets are custom properties so a host can lay the button out itself without ::ng-deep.
  styles: [
    `
      :host {
        display: var(--resource-explorer-display, block);
        height: var(--resource-explorer-height, 0);
      }

      .explorer-button {
        color: #646465;
        transform: scale(var(--resource-explorer-scale, 0.8));
        position: relative;
        top: var(--resource-explorer-top, -15px);
      }
    `,
  ],
})
export class ResourceExplorerButtonComponent {
  @Input({ required: true }) resourceIri!: string;
  @Input() ariaLabel?: string;
  @Output() resourceDeleted = new EventEmitter<ReadResource>();

  private readonly _resourceFetcher = inject(ResourceFetcherService, { optional: true });

  constructor(private readonly _dialog: MatDialog) {}
  tryDialog() {
    from(import('../resource-fetcher-dialog.component').then(m => m.ResourceFetcherDialogComponent)).subscribe(
      ResourceFetcherDialogComponent => {
        const dialogRef = this._dialog.open(ResourceFetcherDialogComponent, {
          ...DspDialogConfig.dialogDrawerConfig({ resourceIri: this.resourceIri }, true),
          width: `${1200 - this._dialog.openDialogs.length * 40}px`,
        });
        dialogRef.componentInstance.afterResourceDeleted.subscribe(resource => {
          this._resourceFetcher?.linkedResourceDeleted(resource);
          this.resourceDeleted.emit(resource);
        });
      }
    );
  }
}
