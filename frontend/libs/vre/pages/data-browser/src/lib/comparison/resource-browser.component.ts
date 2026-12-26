import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges } from '@angular/core';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { AngularSplitModule } from 'angular-split';
import { ResourcesListComponent } from '../list-view/resources-list.component';
import { MultipleViewerComponent } from './multiple-viewer.component';
import { MultipleViewerService } from './multiple-viewer.service';

@Component({
  selector: 'app-resource-browser',
  template: `
    <as-split direction="horizontal">
      <as-split-area [size]="30">
        <app-resources-list
          [resources]="data.resources"
          [showProjectShortname]="showProjectShortname"
          [showResourceClass]="showResourceClass"
          [loading]="loading" />
      </as-split-area>
      <as-split-area [size]="70" cdkScrollable>
        <app-multiple-viewer (afterResourceDeleted)="onResourceDeleted()" />
      </as-split-area>
    </as-split>
  `,
  providers: [MultipleViewerService],
  imports: [AngularSplitModule, ResourcesListComponent, MultipleViewerComponent],
})
export class ResourceBrowserComponent implements OnInit, OnChanges {
  @Input({ required: true }) data!: { resources: ReadResource[]; selectFirstResource: boolean };
  @Input() searchKeyword?: string;
  @Input() showProjectShortname = false;
  @Input() showResourceClass = false;
  @Input() loading = false;
  @Output() afterResourceDeleted = new EventEmitter<{ viewerIsEmpty: boolean }>();

  private _keepSelection = false;

  constructor(private readonly _multipleViewerService: MultipleViewerService) {}

  ngOnInit() {
    this._multipleViewerService.searchKeyword = this.searchKeyword;
  }
  ngOnChanges(changes: SimpleChanges) {
    if (!changes['data']) {
      return;
    }

    if (this._keepSelection) {
      this._keepSelection = false;
      return;
    }

    if (!this._multipleViewerService.selectMode && this.data.selectFirstResource && this.data.resources.length > 0) {
      this._multipleViewerService.selectOneResource(this.data.resources[0]);
    }
  }

  onResourceDeleted() {
    this._keepSelection = true;
    this.afterResourceDeleted.emit({ viewerIsEmpty: !this._multipleViewerService.hasSelection });
  }
}
