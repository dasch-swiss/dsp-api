import { TestBed } from '@angular/core/testing';
import { UpdateRetryStatusService } from './update-retry-status.service';

describe('UpdateRetryStatusService', () => {
  let service: UpdateRetryStatusService;

  beforeEach(() => {
    service = TestBed.inject(UpdateRetryStatusService);
  });

  it('counts the requests being resent', () => {
    service.retryStarted();
    service.retryStarted();
    expect(service.activeRetries()).toBe(2);

    service.retryEnded();
    expect(service.activeRetries()).toBe(1);

    service.retryEnded();
    expect(service.activeRetries()).toBe(0);
  });

  it('never counts below zero', () => {
    service.retryEnded();

    expect(service.activeRetries()).toBe(0);
  });
});
