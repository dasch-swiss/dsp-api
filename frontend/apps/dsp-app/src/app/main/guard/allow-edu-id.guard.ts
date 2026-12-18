import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AppConfigService, RouteConstants } from '@dasch-swiss/vre/core/config';

export const allowEduIdGuard: CanActivateFn = () =>
  inject(AppConfigService).dspFeatureFlagsConfig.allowEduIdLogin ||
  inject(Router).createUrlTree([RouteConstants.notFound]);
