import { Component, EventEmitter, Inject, inject, Output } from '@angular/core';
import { ApiResponseError, Constants, CreateValue, KnoraApiConnection, UpdateResource } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { TranslateService } from '@ngx-translate/core';
import { finalize } from 'rxjs/operators';
import { ResourceFetcherService } from '../../../representation/resource-fetcher.service';
import { FormValueGroup } from './form-value-array.type';
import { PropertyValueEditComponent } from './property-value-edit.component';
import { PropertyValueService } from './property-value.service';
import { propertiesTypeMapping } from './resource-payloads-mapping';

@Component({
  selector: 'app-property-value-add',
  imports: [PropertyValueEditComponent],
  template: ` <app-property-value-edit
    [readValue]="undefined"
    [saving]="saving"
    (afterEdit)="addItem($event)"
    (afterUndo)="stopAdding.emit()" />`,
})
export class PropertyValueAddComponent {
  @Output() stopAdding = new EventEmitter<void>();
  saving = false;

  private readonly _translateService = inject(TranslateService);

  constructor(
    public propertyValueService: PropertyValueService,
    @Inject(DspApiConnectionToken)
    private _dspApiConnection: KnoraApiConnection,
    private _resourceFetcherService: ResourceFetcherService,
    private _notification: NotificationService
  ) {}

  addItem(group: FormValueGroup) {
    this.saving = true;

    const createVal = propertiesTypeMapping
      .get(this.propertyValueService.propertyDefinition.objectType!)!
      .createValue(group.controls.item.value, this.propertyValueService.propertyDefinition);

    if (group.controls.comment.value) {
      createVal.valueHasComment = group.controls.comment.value;
    }

    const resource = this.propertyValueService.editModeData.resource;
    const updateRes = new UpdateResource();
    updateRes.id = resource.id;
    updateRes.type = resource.type;
    updateRes.property = this.propertyValueService.propertyDefinition.id;
    updateRes.value = createVal;

    this._dspApiConnection.v2.values
      .createValue(updateRes as UpdateResource<CreateValue>)
      .pipe(
        finalize(() => {
          this.saving = false;
        })
      )
      .subscribe({
        next: () => {
          this._resourceFetcherService.reload();
          this.stopAdding.emit();
        },
        error: e => {
          if (e instanceof ApiResponseError && e.status === 400) {
            // RegionPreviewValue: surface the real API rejection (e.g. "not a Region") via the global
            // AppErrorHandler, which extracts the DSP BadRequestException message. Other value types keep
            // the generic "value already exists" message.
            if (this.propertyValueService.propertyDefinition.objectType === Constants.RegionPreviewValue) {
              throw e;
            }
            this._notification.openSnackBar(
              this._translateService.instant('resourceEditor.resourceProperties.valueAlreadyExists')
            );
            return;
          }
          throw e;
        },
      });
  }
}
