import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { UserService } from '@dasch-swiss/vre/core/session';
import { provideTranslateService } from '@ngx-translate/core';
import { BehaviorSubject } from 'rxjs';
import { SettingsPageComponent } from './settings-page.component';

describe('SettingsPageComponent', () => {
  let fixture: ComponentFixture<SettingsPageComponent>;
  let isSysAdmin$: BehaviorSubject<boolean>;

  const entry = () => fixture.nativeElement.querySelector('[data-cy="settings-nav-resource-descriptions"]');

  beforeEach(async () => {
    isSysAdmin$ = new BehaviorSubject(false);

    await TestBed.configureTestingModule({
      imports: [SettingsPageComponent],
      providers: [provideRouter([]), provideTranslateService(), { provide: UserService, useValue: { isSysAdmin$ } }],
    }).compileComponents();

    fixture = TestBed.createComponent(SettingsPageComponent);
  });

  it('offers the resource descriptions entry to a system administrator', () => {
    isSysAdmin$.next(true);
    fixture.detectChanges();

    expect(entry()).not.toBeNull();
  });

  it('hides the resource descriptions entry from everyone else', () => {
    fixture.detectChanges();

    expect(entry()).toBeNull();
  });
});
