import { HttpErrorResponse, HttpEvent, HttpEventType, HttpResponse } from '@angular/common/http';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Constants } from '@dasch-swiss/dsp-js';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject } from 'rxjs';
import { UploadedFileResponse } from '../representation/upload/upload-file-response.interface';
import { UploadFileService } from '../representation/upload/upload-file.service';
import { UploadComponent } from './upload.component';

describe('UploadComponent', () => {
  let component: UploadComponent;
  let fixture: ComponentFixture<UploadComponent>;
  let notificationServiceMock: jest.Mocked<NotificationService>;
  let uploadServiceMock: { upload: jest.Mock };

  beforeEach(async () => {
    notificationServiceMock = {
      openSnackBar: jest.fn(),
    } as unknown as jest.Mocked<NotificationService>;
    uploadServiceMock = { upload: jest.fn() };

    await TestBed.configureTestingModule({
      imports: [UploadComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        provideTranslateService(),
        { provide: NotificationService, useValue: notificationServiceMock },
        { provide: UploadFileService, useValue: uploadServiceMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UploadComponent);
    component = fixture.componentInstance;
    component.projectShortcode = '0001';
    component.representation = Constants.HasStillImageFileValue;
    fixture.detectChanges();
  });

  describe('addFile', () => {
    it.each([
      ['test.svg', 'image/svg+xml'],
      ['test.jpg', 'image/jpeg'],
      ['test.png', 'image/png'],
      ['test.PNG', 'image/png'],
    ])('should accept %s', (filename, mimeType) => {
      const file = new File(['content'], filename, { type: mimeType });
      const uploadSpy = jest.spyOn(component as any, '_uploadProjectFile').mockImplementation(() => {});

      component.addFile(file);

      expect(uploadSpy).toHaveBeenCalledWith(file);
      expect(notificationServiceMock.openSnackBar).not.toHaveBeenCalled();
    });

    it.each([
      ['test.exe', 'application/octet-stream'],
      ['test.xyz', 'application/octet-stream'],
      ['test.mp4', 'video/mp4'],
    ])('should reject %s', (filename, mimeType) => {
      const file = new File(['content'], filename, { type: mimeType });

      component.addFile(file);

      expect(notificationServiceMock.openSnackBar).toHaveBeenCalled();
    });
  });

  describe('failed upload', () => {
    const query = (cy: string) => fixture.nativeElement.querySelector(`[data-cy="${cy}"]`) as HTMLElement | null;

    const failFirstUpload = async (file: File) => {
      const firstAttempt = new Subject<HttpEvent<UploadedFileResponse>>();
      uploadServiceMock.upload.mockReturnValueOnce(firstAttempt);
      component.addFile(file);
      firstAttempt.error(new HttpErrorResponse({ status: 500 }));
      fixture.detectChanges();
      await fixture.whenStable();
    };

    it('shows the failed state with focus on "Retry upload"', async () => {
      await failFirstUpload(new File(['content'], 'test.png', { type: 'image/png' }));

      const retryButton = query('upload-retry');
      expect(retryButton).not.toBeNull();
      expect(query('upload-choose-another')).not.toBeNull();
      expect(document.activeElement).toBe(retryButton);
      expect(retryButton!.getAttribute('aria-describedby')).toBe(query('upload-failure-text')!.id);
      expect(query('upload-failure-text')!.textContent!.trim()).not.toBe('');
      expect(query('upload-file')).not.toBeNull();
      expect(notificationServiceMock.openSnackBar).not.toHaveBeenCalled();
    });

    it('moves focus to "Retry upload" from a container of the upload, such as the dialog', async () => {
      const container = fixture.nativeElement.parentElement as HTMLElement;
      container.tabIndex = -1;
      const attempt = new Subject<HttpEvent<UploadedFileResponse>>();
      uploadServiceMock.upload.mockReturnValueOnce(attempt);
      component.addFile(new File(['content'], 'test.png', { type: 'image/png' }));
      fixture.detectChanges();
      container.focus();
      attempt.error(new HttpErrorResponse({ status: 500 }));
      fixture.detectChanges();
      await fixture.whenStable();

      expect(document.activeElement).toBe(query('upload-retry'));
    });

    it('leaves focus on another field the user moved to while the upload ran', async () => {
      const otherField = document.createElement('input');
      document.body.appendChild(otherField);
      try {
        const attempt = new Subject<HttpEvent<UploadedFileResponse>>();
        uploadServiceMock.upload.mockReturnValueOnce(attempt);
        component.addFile(new File(['content'], 'test.png', { type: 'image/png' }));
        fixture.detectChanges();
        otherField.focus();
        attempt.error(new HttpErrorResponse({ status: 500 }));
        fixture.detectChanges();
        await fixture.whenStable();

        expect(query('upload-retry')).not.toBeNull();
        expect(document.activeElement).toBe(otherField);
      } finally {
        otherField.remove();
      }
    });

    it('resends the same file on "Retry upload", restarts progress from 0 and emits the uploaded file', async () => {
      const file = new File(['content'], 'test.png', { type: 'image/png' });
      await failFirstUpload(file);
      const secondAttempt = new Subject<HttpEvent<UploadedFileResponse>>();
      uploadServiceMock.upload.mockReturnValueOnce(secondAttempt);
      const uploaded = jest.fn();
      component.afterFileUploaded.subscribe(uploaded);

      query('upload-retry')!.click();
      fixture.detectChanges();
      expect(document.activeElement).toBe(fixture.nativeElement.querySelector('.upload-progress'));
      secondAttempt.next({ type: HttpEventType.UploadProgress, loaded: 10, total: 10 });
      expect(component.uploadProgress).toBe(100);
      expect(component.processing).toBe(true);
      secondAttempt.next({ type: HttpEventType.Sent });
      expect(component.uploadProgress).toBe(0);
      expect(component.processing).toBe(false);
      const response = { internalFilename: 'abc.jp2' } as UploadedFileResponse;
      secondAttempt.next(new HttpResponse({ body: response }));
      secondAttempt.complete();
      fixture.detectChanges();

      expect(uploadServiceMock.upload).toHaveBeenNthCalledWith(2, file, '0001');
      expect(uploaded).toHaveBeenCalledWith(response);
      expect(component.failedFile).toBeNull();
      expect(query('upload-retry')).toBeNull();
      expect(query('upload-failure-text')!.textContent!.trim()).toBe('');
    });
  });
});
