import { TestBed } from '@angular/core/testing';
import { Constants, ReadResource } from '@dasch-swiss/dsp-js';
import { ResourceFetcherService } from '@dasch-swiss/vre/resource-editor/resource-editor';
import { DspResource, PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { BehaviorSubject, Subject } from 'rxjs';
import { TablePropertyCellComponent } from './table-property-cell.component';

describe('TablePropertyCellComponent', () => {
  const row = { id: 'http://rdfh.ch/0001/row', type: 'http://example.org/Thing' } as ReadResource;

  const setup = () => {
    const resource$ = new BehaviorSubject<DspResource | undefined>(undefined);
    const incomingResourceGone$ = new Subject<ReadResource>();
    const erased$ = new Subject<void>();
    const prime = (resource: DspResource) => resource$.next(resource);
    TestBed.overrideComponent(TablePropertyCellComponent, {
      set: {
        template: '',
        imports: [],
        providers: [
          { provide: ResourceFetcherService, useValue: { resource$, incomingResourceGone$, erased$, prime } },
        ],
      },
    });
    const fixture = TestBed.createComponent(TablePropertyCellComponent);
    fixture.componentRef.setInput('dspResource', { res: row } as DspResource);
    fixture.componentRef.setInput('myProperty', { values: [] } as unknown as PropertyInfoValues);
    const deleted = jest.fn();
    const reloaded = jest.fn();
    fixture.componentInstance.resourceDeleted.subscribe(deleted);
    fixture.componentInstance.resourceReloaded.subscribe(reloaded);
    fixture.detectChanges();
    return { resource$, incomingResourceGone$, erased$, deleted, reloaded };
  };

  it('announces a resource deleted in a dialog opened from the cell', () => {
    const { incomingResourceGone$, deleted } = setup();
    const linked = { id: 'http://rdfh.ch/0001/linked' } as ReadResource;

    incomingResourceGone$.next(linked);

    expect(deleted).toHaveBeenCalledWith(linked);
  });

  it('announces its own row as deleted instead of reloaded', () => {
    const { resource$, deleted, reloaded } = setup();
    const gone = { ...row, type: Constants.DeletedResource } as ReadResource;

    resource$.next({ res: gone } as DspResource);

    expect(deleted).toHaveBeenCalledWith(gone);
    expect(reloaded).not.toHaveBeenCalled();
  });

  it('announces its own row when it was erased', () => {
    const { erased$, deleted } = setup();

    erased$.next();

    expect(deleted).toHaveBeenCalledWith(row);
  });

  it('announces a saved row as reloaded', () => {
    const { resource$, deleted, reloaded } = setup();
    const saved = { ...row } as ReadResource;

    resource$.next({ res: saved } as DspResource);

    expect(reloaded).toHaveBeenCalledWith(saved);
    expect(deleted).not.toHaveBeenCalled();
  });
});
