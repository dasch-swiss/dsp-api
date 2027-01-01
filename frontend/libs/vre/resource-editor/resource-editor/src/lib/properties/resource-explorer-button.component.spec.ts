import { EventEmitter } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { ResourceFetcherService } from '../representation/resource-fetcher.service';
import { ResourceExplorerButtonComponent } from './resource-explorer-button.component';

describe('ResourceExplorerButtonComponent', () => {
  const deleted = { id: 'http://rdfh.ch/0854/deleted' } as ReadResource;

  const openDialog = async (fetcher: Partial<ResourceFetcherService> | null) => {
    const afterResourceDeleted = new EventEmitter<ReadResource>();
    let opened!: () => void;
    const dialogOpened = new Promise<void>(resolve => (opened = resolve));
    const open = jest.fn(() => {
      opened();
      return { componentInstance: { afterResourceDeleted } };
    });
    TestBed.configureTestingModule({
      providers: [
        { provide: MatDialog, useValue: { open, openDialogs: [] } },
        { provide: ResourceFetcherService, useValue: fetcher },
      ],
    });
    const button = TestBed.createComponent(ResourceExplorerButtonComponent).componentInstance;
    const announced = jest.fn();
    button.resourceDeleted.subscribe(announced);
    button.resourceIri = deleted.id;
    button.tryDialog();
    await dialogOpened;
    return { afterResourceDeleted, announced };
  };

  it('tells the resource behind the dialog when the opened one was deleted', async () => {
    const linkedResourceDeleted = jest.fn();
    const { afterResourceDeleted, announced } = await openDialog({ linkedResourceDeleted });

    afterResourceDeleted.emit(deleted);

    expect(linkedResourceDeleted).toHaveBeenCalledWith(deleted);
    expect(announced).toHaveBeenCalledWith(deleted);
  });

  it('tells its host where no resource is behind the dialog', async () => {
    const { afterResourceDeleted, announced } = await openDialog(null);

    afterResourceDeleted.emit(deleted);

    expect(announced).toHaveBeenCalledWith(deleted);
  });
});
