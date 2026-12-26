import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject } from 'rxjs';
import { EraseResourceDialogComponent } from './erase-resource-dialog.component';

describe('EraseResourceDialogComponent', () => {
  const setup = () => {
    const answer = new Subject<unknown>();
    const close = jest.fn();
    TestBed.configureTestingModule({
      imports: [EraseResourceDialogComponent],
      providers: [
        provideTranslateService(),
        { provide: DspApiConnectionToken, useValue: { v2: { res: { eraseResource: () => answer } } } },
        { provide: MAT_DIALOG_DATA, useValue: { id: 'http://rdfh.ch/0854/r', type: 'Thing' } },
        { provide: MatDialogRef, useValue: { close } },
      ],
    }).overrideComponent(EraseResourceDialogComponent, { set: { template: '', imports: [] } });
    const dialog = TestBed.createComponent(EraseResourceDialogComponent).componentInstance;
    dialog.eraseForm.controls.comment.setValue('a duplicate');
    dialog.submit();
    return { answer, close };
  };

  it('closes with true only once the resource is erased', () => {
    const { answer, close } = setup();
    expect(close).not.toHaveBeenCalled();

    answer.next({});

    expect(close).toHaveBeenCalledWith(true);
  });
});
