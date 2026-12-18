import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { AppConfigService, RouteConstants } from '@dasch-swiss/vre/core/config';
import { allowEduIdGuard } from './allow-edu-id.guard';

describe('allowEduIdGuard', () => {
  const notFoundTree = { toString: () => '/404' } as UrlTree;
  let routerMock: jest.Mocked<Pick<Router, 'createUrlTree'>>;

  const runGuard = (allowEduIdLogin: boolean) => {
    routerMock = { createUrlTree: jest.fn().mockReturnValue(notFoundTree) };
    TestBed.configureTestingModule({
      providers: [
        { provide: AppConfigService, useValue: { dspFeatureFlagsConfig: { allowEduIdLogin } } },
        { provide: Router, useValue: routerMock },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      allowEduIdGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
  };

  afterEach(() => {
    jest.clearAllMocks();
  });

  it('should activate the route when edu-ID sign-in is on', () => {
    expect(runGuard(true)).toBe(true);
    expect(routerMock.createUrlTree).not.toHaveBeenCalled();
  });

  it('should redirect to not-found when edu-ID sign-in is off', () => {
    expect(runGuard(false)).toBe(notFoundTree);
    expect(routerMock.createUrlTree).toHaveBeenCalledWith([RouteConstants.notFound]);
  });
});
