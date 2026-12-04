import { Component, Inject, Input } from '@angular/core';
import { KnoraApiConnection, UpdateResource, UpdateValue } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { finalize } from 'rxjs';
import { ResourceFetcherService } from '../../../representation/resource-fetcher.service';
import { FormValueGroup } from './form-value-array.type';
import { PropertyValueEditComponent } from './property-value-edit.component';
import { PropertyValueService } from './property-value.service';
import { propertiesTypeMapping } from './resource-payloads-mapping';

@Component({
  selector: 'app-property-value-update',
  imports: [PropertyValueEditComponent],
  template: ` <app-property-value-edit
    [readValue]="propertyValueService.editModeData.values[index]"
    [saving]="saving"
    (afterEdit)="update($event)"
    (afterUndo)="goToDisplayMode()" />`,
})
export class PropertyValueUpdateComponent {
  @Input({ required: true }) index!: number;
  saving = false;

  constructor(
    @Inject(DspApiConnectionToken) private readonly _dspApiConnection: KnoraApiConnection,
    private readonly _resourceFetcherService: ResourceFetcherService,
    public propertyValueService: PropertyValueService
  ) {}

  goToDisplayMode() {
    this.propertyValueService.toggleOpenedValue(this.index);
  }

  update(group: FormValueGroup) {
    this.saving = true;

    this._dspApiConnection.v2.values
      .updateValue(this._getPayload(this.index, group))
      .pipe(
        finalize(() => {
          this.saving = false;
        })
      )
      .subscribe({
        next: () => {
          this._resourceFetcherService.reload();
          this.propertyValueService.toggleOpenedValue(this.index);
        },
        // Surface the API rejection (e.g. re-pointing to a non-Region) via the global AppErrorHandler
        // instead of silently swallowing it.
        error: e => {
          throw e;
        },
      });
  }

  private _getPayload(index: number, group: FormValueGroup) {
    const updateResource = new UpdateResource<UpdateValue>();
    const { resource, values } = this.propertyValueService.editModeData;
    updateResource.id = resource.id;
    updateResource.property = values[index].property;
    updateResource.type = resource.type;
    updateResource.value = this._getUpdatedValue(index, group);
    return updateResource;
  }

  private _getUpdatedValue(index: number, group: FormValueGroup) {
    const values = this.propertyValueService.editModeData.values;
    const id = values[index].id;
    const entity = propertiesTypeMapping
      .get(this.propertyValueService.propertyDefinition.objectType!)!
      .updateValue(id, group.controls.item.value, this.propertyValueService.propertyDefinition);
    if (group.controls.comment.value) {
      entity.valueHasComment = group.controls.comment.value;
    }
    return entity;
  }
}
