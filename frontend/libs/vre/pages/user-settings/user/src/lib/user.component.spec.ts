import { Component, CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AppConfigService, RouteConstants } from '@dasch-swiss/vre/core/config';
import { CenteredLayoutComponent } from '@dasch-swiss/vre/ui/ui';
import { provideTranslateService } from '@ngx-translate/core';
import { ProfileComponent } from './profile/profile.component';
import { UserComponent } from './user.component';

@Component({ template: '' })
class TabContentStubComponent {}

const TABS = [RouteConstants.userAccount, RouteConstants.projects, RouteConstants.eduId];

describe('UserComponent', () => {
  const tabSelection = async (url: string) => {
    const harness = await RouterTestingHarness.create(url);
    await harness.fixture.whenStable();
    harness.detectChanges();
    const tabs = Array.from(harness.routeNativeElement?.querySelectorAll<HTMLAnchorElement>('a[mat-tab-link]') ?? []);
    return tabs.map(tab => [tab.getAttribute('href'), tab.getAttribute('aria-selected')]);
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([
          {
            path: RouteConstants.myProfile,
            component: UserComponent,
            children: TABS.map(path => ({
              path,
              component: TabContentStubComponent,
            })),
          },
        ]),
        { provide: AppConfigService, useValue: { dspFeatureFlagsConfig: { allowEduIdLogin: true } } },
      ],
    }).overrideComponent(UserComponent, {
      remove: { imports: [CenteredLayoutComponent, ProfileComponent] },
      add: { schemas: [CUSTOM_ELEMENTS_SCHEMA] },
    });
  });

  it.each(TABS)('should mark only the tab of /%s as selected', async active => {
    const selection = await tabSelection(`/${RouteConstants.myProfile}/${active}`);

    expect(selection).toEqual(
      TABS.map(tab => [`/${RouteConstants.myProfile}/${tab}`, tab === active ? 'true' : 'false'])
    );
  });
});
