import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { of } from 'rxjs';
import { UsersTabService } from '../users-tab.service';
import { UsersListRowMenuComponent } from './users-list-row-menu.component';

describe('UsersListRowMenuComponent.askToUpdateSystemAdminMembership', () => {
  const me = { id: 'http://rdfh.ch/users/me', username: 'me' } as ReadUser;
  const other = { id: 'http://rdfh.ch/users/other', username: 'other' } as ReadUser;

  const removeSystemAdmin = (user: ReadUser) => {
    const router = { navigate: jest.fn() };
    const userService = { currentUser: me, reloadUser: jest.fn().mockReturnValue(of(me)) };
    const usersTabService = { reloadUsers: jest.fn() };
    new UsersListRowMenuComponent(
      {} as MatDialog,
      router as unknown as Router,
      userService as unknown as UserService,
      { afterConfirmation: () => of(true) } as unknown as DialogService,
      { updateSystemAdminMembership: () => of({}) } as unknown as UserApiService,
      usersTabService as unknown as UsersTabService
    ).askToUpdateSystemAdminMembership(user, false);
    return { router, userService, usersTabService };
  };

  it("reloads the account and leaves the system administration after giving up one's own right", () => {
    const { router, userService, usersTabService } = removeSystemAdmin(me);

    expect(userService.reloadUser).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith([RouteConstants.home]);
    expect(usersTabService.reloadUsers).not.toHaveBeenCalled();
  });

  it("reloads the list after a change of someone else's right", () => {
    const { router, userService, usersTabService } = removeSystemAdmin(other);

    expect(usersTabService.reloadUsers).toHaveBeenCalledTimes(1);
    expect(userService.reloadUser).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
