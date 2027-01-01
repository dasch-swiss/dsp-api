import { Component, EventEmitter, Inject, Output } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { ClosingDialogComponent } from '@dasch-swiss/vre/ui/ui';
import { ResourceFetcherComponent } from './resource-fetcher.component';

export interface ResourceFetcherDialogProps {
  resourceIri: string;
  index: number;
}

@Component({
  selector: 'app-resource-fetcher-dialog',
  template: `
    <app-closing-dialog data-cy="resource-dialog">
      <app-resource-fetcher
        [resourceIri]="data.resourceIri"
        (afterResourceDeleted)="afterResourceDeleted.emit($event)" />
    </app-closing-dialog>
  `,
  imports: [ClosingDialogComponent, ResourceFetcherComponent],
})
export class ResourceFetcherDialogComponent {
  @Output() afterResourceDeleted = new EventEmitter<ReadResource>();

  constructor(
    @Inject(MAT_DIALOG_DATA) public data: ResourceFetcherDialogProps,
    public _dialogRef: MatDialogRef<any>
  ) {}
}
