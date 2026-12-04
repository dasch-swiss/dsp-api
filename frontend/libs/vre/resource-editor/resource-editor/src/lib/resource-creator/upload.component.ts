import { HttpEventType } from '@angular/common/http';
import {
  afterNextRender,
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  EventEmitter,
  inject,
  Injector,
  Input,
  Output,
  ViewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Constants } from '@dasch-swiss/dsp-js';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { DragDropDirective } from '@dasch-swiss/vre/ui/ui';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { FileRepresentationType } from '../representation/file-representation.type';
import { UploadedFileResponse } from '../representation/upload/upload-file-response.interface';
import { UploadFileService } from '../representation/upload/upload-file.service';

let nextUploadId = 0;

@Component({
  selector: 'app-upload',
  template: `
    <input hidden type="file" data-cy="upload-file" (change)="addFileFromClick($event)" #fileInput />
    <div class="failure-text" data-cy="upload-failure-text" [id]="failureTextId">
      @if (failedFile) {
        {{ 'resourceEditor.resourceCreator.upload.failed' | translate: { fileName: failedFile.name } }}
      }
    </div>
    @if (failedFile) {
      <div class="failed-actions">
        <button
          mat-stroked-button
          type="button"
          data-cy="upload-retry"
          #retryButton
          [attr.aria-describedby]="failureTextId"
          (click)="retryUpload()">
          {{ 'resourceEditor.resourceCreator.upload.retry' | translate }}
        </button>
        <button mat-stroked-button type="button" data-cy="upload-choose-another" (click)="fileInput.click()">
          {{ 'resourceEditor.resourceCreator.upload.chooseAnother' | translate }}
        </button>
      </div>
    } @else if (!loading) {
      <div appDragDrop (click)="fileInput.click()" (fileDropped)="addFile($event.item(0))" class="zone">
        <mat-icon style="transform: scale(1.6); margin: 8px 0; color: gray">cloud_upload</mat-icon>
        <div class="mat-subtitle-1">{{ 'resourceEditor.resourceCreator.upload.dragAndDrop' | translate }}</div>
        <div class="mat-subtitle-2">
          {{
            _translateService.instant('resourceEditor.resourceCreator.upload.fileTypesSupported', {
              types: allowedFileTypes.join(', '),
            })
          }}
        </div>
      </div>
    } @else {
      <div class="upload-progress" tabindex="-1" #progress>
        @if (!processing) {
          <mat-progress-bar mode="determinate" [value]="uploadProgress"></mat-progress-bar>
          <div class="progress-text">
            {{ uploadProgress + ' %' }}
          </div>
        } @else {
          <mat-progress-bar mode="indeterminate"></mat-progress-bar>
          <div class="progress-text">{{ 'resourceEditor.resourceCreator.upload.processingFile' | translate }}</div>
        }
      </div>
    }
  `,
  styles: [
    `
      .zone {
        cursor: pointer;
        text-align: center;
        padding: 16px;
        border: 1px gray dashed;
      }

      .zone:hover {
        background: #ececec !important;
      }

      .upload-progress {
        padding: 16px;
        text-align: center;
      }

      .progress-text {
        margin-top: 8px;
        font-size: 14px;
        color: #666;
      }

      mat-progress-bar {
        margin-bottom: 8px;
      }

      .failure-text:not(:empty) {
        margin-bottom: 8px;
      }

      .failed-actions {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;
        padding: 16px 0;
      }
    `,
  ],
  imports: [DragDropDirective, MatButtonModule, MatIconModule, MatProgressBarModule, TranslatePipe],
})
export class UploadComponent {
  @Input({ required: true }) representation!: FileRepresentationType;
  @Input({ required: true }) projectShortcode!: string;
  @Output() afterFileUploaded = new EventEmitter<UploadedFileResponse>();
  @ViewChild('fileInput') fileInput!: ElementRef<HTMLInputElement>;
  @ViewChild('retryButton', { read: ElementRef }) retryButton?: ElementRef<HTMLButtonElement>;
  @ViewChild('progress') progress?: ElementRef<HTMLElement>;

  loading = false;
  uploadProgress = 0;
  processing = false;
  /** The file whose upload failed; kept so that "Retry upload" resends it without the user picking it again. */
  failedFile: File | null = null;
  readonly failureTextId = `app-upload-failure-${nextUploadId++}`;

  private readonly _fileTypesMapping = {
    [Constants.HasMovingImageFileValue]: ['mp4'],
    [Constants.HasAudioFileValue]: ['mp3', 'wav'],
    [Constants.HasDocumentFileValue]: ['doc', 'docx', 'epub', 'pdf', 'ppt', 'pptx', 'xls', 'xlsx'],
    [Constants.HasTextFileValue]: ['csv', 'htm', 'html', 'json', 'odd', 'rng', 'txt', 'xml', 'xsd', 'xsl'],
    [Constants.HasArchiveFileValue]: ['7z', 'gz', 'gzip', 'tar', 'tgz', 'z', 'zip'],
    [Constants.HasStillImageFileValue]: ['jp2', 'jpg', 'jpeg', 'png', 'svg', 'tif', 'tiff'],
  } as const;

  get allowedFileTypes() {
    return this._fileTypesMapping[this.representation];
  }

  readonly _translateService = inject(TranslateService);
  private readonly _injector = inject(Injector);
  private readonly _destroyRef = inject(DestroyRef);
  private readonly _host = inject<ElementRef<HTMLElement>>(ElementRef);

  constructor(
    private readonly _notification: NotificationService,
    private readonly _upload: UploadFileService,
    private readonly _cdr: ChangeDetectorRef
  ) {}

  addFileFromClick(event: any) {
    this.addFile(event.target.files[0]);
  }

  addFile(file: File) {
    const regex = /\.([^.\\/:*?"<>|\r\n]+)$/;
    const supportedExtensions = file.name.match(regex);
    const fileExtension = supportedExtensions![1].toLowerCase();
    if (!supportedExtensions || !this.allowedFileTypes.some(extensions => fileExtension === extensions)) {
      this._notification.openSnackBar(
        this._translateService.instant('resourceEditor.resourceCreator.upload.extensionNotSupported', {
          extension: fileExtension,
        })
      );
      return;
    }

    this._uploadProjectFile(file);
  }

  retryUpload() {
    if (this.failedFile) {
      this._uploadProjectFile(this.failedFile);
    }
  }

  private _uploadProjectFile(file: File): void {
    // Starting an upload removes the focused button; focus moves to the progress instead of falling to <body>.
    if (this._host.nativeElement.contains(document.activeElement)) {
      afterNextRender(() => this.progress?.nativeElement.focus(), { injector: this._injector });
    }
    this.failedFile = null;
    this.loading = true;
    this.uploadProgress = 0;
    this._upload
      .upload(file, this.projectShortcode)
      .pipe(
        finalize(() => {
          this.loading = false;
          this.uploadProgress = 0;
          this.processing = false;
          this._cdr.markForCheck();
        }),
        takeUntilDestroyed(this._destroyRef)
      )
      .subscribe({
        next: event => {
          // The retry interceptor resends a refused upload, which emits Sent again: progress restarts from 0.
          if (event.type === HttpEventType.Sent) {
            this.uploadProgress = 0;
            this.processing = false;
            this._cdr.markForCheck();
          } else if (event.type === HttpEventType.UploadProgress) {
            if (event.total) {
              this.uploadProgress = Math.round((100 * event.loaded) / event.total);

              if (event.loaded === event.total) {
                this.processing = true;
              }

              this._cdr.markForCheck();
            }
          } else if (event.type === HttpEventType.Response) {
            this.afterFileUploaded.emit(event.body as UploadedFileResponse);
          }
        },
        error: () => {
          this.failedFile = file;
          this._cdr.markForCheck();
          // A user who moved on to another field while the upload ran keeps their focus there. Focus on a container
          // of the upload (the dialog, after the click-only drop zone was used) or on <body> still moves.
          const active = document.activeElement;
          const host = this._host.nativeElement;
          if (!active || host.contains(active) || active.contains(host)) {
            afterNextRender(() => this.retryButton?.nativeElement.focus(), { injector: this._injector });
          }
        },
      });

    this.fileInput.nativeElement.value = '';
  }
}
