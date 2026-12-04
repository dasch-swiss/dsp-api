import { ComponentFixture, TestBed } from '@angular/core/testing';
import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { provideTranslateService } from '@ngx-translate/core';
import { UpdateBannerComponent } from './update-banner.component';

describe('UpdateBannerComponent', () => {
  let fixture: ComponentFixture<UpdateBannerComponent>;
  let retryStatus: UpdateRetryStatusService;

  const status = (): HTMLElement => fixture.nativeElement.querySelector('[role="status"]');

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [UpdateBannerComponent],
      providers: [provideTranslateService()],
    });
    fixture = TestBed.createComponent(UpdateBannerComponent);
    retryStatus = TestBed.inject(UpdateRetryStatusService);
    fixture.detectChanges();
  });

  it('renders an empty status region while no request is resent', () => {
    expect(status()).not.toBeNull();
    expect(status().textContent?.trim()).toBe('');
  });

  it('shows the notice in the same region while a request is resent, and removes it afterwards', () => {
    const region = status();

    retryStatus.retryStarted();
    fixture.detectChanges();
    expect(status()).toBe(region);
    expect(region.textContent).toContain('ui.updateBanner.message');

    retryStatus.retryEnded();
    fixture.detectChanges();
    expect(region.textContent?.trim()).toBe('');
  });

  it('contains nothing focusable', () => {
    retryStatus.retryStarted();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('button, a, input, [tabindex]')).toBeNull();
  });
});
