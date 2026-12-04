import { HttpErrorResponse } from '@angular/common/http';
import { Constants } from '@dasch-swiss/dsp-js';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, type Meta, type StoryObj } from '@storybook/angular';
import { throwError } from 'rxjs';
import { expect, waitFor } from 'storybook/test';

import { UploadFileService } from '../representation/upload/upload-file.service';
import { notificationServiceStub } from '../stories.helpers';
import { UploadComponent } from './upload.component';

const meta: Meta<UploadComponent> = {
  title: 'Resource Creator / 1. File Upload / Upload',
  component: UploadComponent,
  decorators: [
    applicationConfig({
      providers: [
        { provide: UploadFileService, useValue: { upload: () => {} } },
        { provide: NotificationService, useValue: notificationServiceStub },
      ],
    }),
  ],
  argTypes: {
    representation: {
      description: 'The type of file representation expected (image, video, audio, etc.).',
      table: { type: { summary: 'FileRepresentationType' }, category: 'State' },
    },
    projectShortcode: {
      description: 'Project shortcode for upload destination.',
      table: { type: { summary: 'string' }, category: 'State' },
    },
    afterFileUploaded: {
      description: 'Emitted with the uploaded file response after successful upload.',
      table: { type: { summary: 'EventEmitter<UploadedFileResponse>' }, category: 'Events' },
    },
  },
};
export default meta;
type Story = StoryObj<UploadComponent>;

export const DefaultView: Story = {
  name: 'Shows drag and drop upload zone',
  args: {
    representation: 'stillImage' as any,
    projectShortcode: 'test',
  },
  play: async ({ canvasElement, step }) => {
    await step('Upload file input is rendered', async () => {
      const input = canvasElement.querySelector('[data-cy="upload-file"]');
      await expect(input).not.toBeNull();
    });
    await step('Upload icon is displayed', async () => {
      const icon = canvasElement.querySelector('mat-icon');
      await expect(icon?.textContent?.trim()).toBe('cloud_upload');
    });
  },
};

export const ShowsRetryWhenUploadFails: Story = {
  name: 'Shows "Retry upload" with focus when the upload fails',
  decorators: [
    applicationConfig({
      providers: [
        {
          provide: UploadFileService,
          useValue: { upload: () => throwError(() => new HttpErrorResponse({ status: 500 })) },
        },
      ],
    }),
  ],
  args: {
    representation: Constants.HasStillImageFileValue,
    projectShortcode: 'test',
  },
  play: async ({ canvasElement, step }) => {
    await step('Pick a file whose upload fails', async () => {
      const input = canvasElement.querySelector<HTMLInputElement>('[data-cy="upload-file"]')!;
      const files = new DataTransfer();
      files.items.add(new File(['content'], 'photo.png', { type: 'image/png' }));
      input.files = files.files;
      input.dispatchEvent(new Event('change'));
    });
    await step('"Retry upload" has focus and is described by the failure text', async () => {
      await waitFor(() => {
        const button = canvasElement.querySelector<HTMLButtonElement>('[data-cy="upload-retry"]');
        const failureText = canvasElement.querySelector('[data-cy="upload-failure-text"]')!;
        expect(button).toHaveFocus();
        expect(button!.getAttribute('aria-describedby')).toBe(failureText.id);
        expect(failureText.textContent).toContain('photo.png');
      });
    });
    await step('"Choose another file" is offered and the file input stays in the DOM', async () => {
      await expect(canvasElement.querySelector('[data-cy="upload-choose-another"]')).not.toBeNull();
      await expect(canvasElement.querySelector('[data-cy="upload-file"]')).not.toBeNull();
    });
  },
};
