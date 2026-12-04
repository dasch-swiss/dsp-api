import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { applicationConfig, componentWrapperDecorator, type Meta, type StoryObj } from '@storybook/angular';
import { expect, within } from 'storybook/test';

import { UpdateBannerComponent } from './update-banner.component';

/** A status service with `count` requests being resent. */
function retryStatusWith(count: number): UpdateRetryStatusService {
  const service = new UpdateRetryStatusService();
  for (let i = 0; i < count; i++) {
    service.retryStarted();
  }
  return service;
}

const meta: Meta<UpdateBannerComponent> = {
  title: 'UI / Update Banner',
  component: UpdateBannerComponent,
};
export default meta;
type Story = StoryObj<UpdateBannerComponent>;

export const ShowsTheNoticeWhileARequestIsResent: Story = {
  name: 'Shows the notice while a request is resent',
  decorators: [applicationConfig({ providers: [{ provide: UpdateRetryStatusService, useValue: retryStatusWith(1) }] })],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);

    await step('The notice is announced through the status region', async () => {
      // findBy waits for the translations to load.
      await expect(await canvas.findByText(/DSP is being updated/i)).toBeInTheDocument();
      await expect(canvas.getByRole('status')).toHaveTextContent(/DSP is being updated/i);
    });
    await step('The notice offers nothing to focus', async () => {
      await expect(canvas.queryByRole('button')).toBeNull();
    });
  },
};

export const SitsAboveTheBottomNotice: Story = {
  name: 'Sits above the notice fixed to the bottom of the page',
  decorators: [
    applicationConfig({ providers: [{ provide: UpdateRetryStatusService, useValue: retryStatusWith(1) }] }),
    componentWrapperDecorator(
      story => `
        <div style="--app-bottom-inset: 48px">
          ${story}
          <div data-cy="bottom-notice"
               style="position: fixed; left: 0; bottom: 0; width: 100%; height: 48px; background: #336790; color: #fff">
            Scheduled maintenance
          </div>
        </div>
      `
    ),
  ],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);

    await step('The notice and the bottom notice do not overlap', async () => {
      const message = await canvas.findByText(/DSP is being updated/i);
      const notice = canvas.getByTestId('bottom-notice');
      await expect(message.getBoundingClientRect().bottom).toBeLessThanOrEqual(notice.getBoundingClientRect().top);
    });
  },
};

export const KeepsAnEmptyStatusRegionOtherwise: Story = {
  name: 'Keeps an empty status region when no request is resent',
  decorators: [applicationConfig({ providers: [{ provide: UpdateRetryStatusService, useValue: retryStatusWith(0) }] })],
  play: async ({ canvasElement, step }) => {
    const canvas = within(canvasElement);

    await step('The status region is rendered without text', async () => {
      await expect(canvas.getByRole('status')).toBeEmptyDOMElement();
    });
  },
};
