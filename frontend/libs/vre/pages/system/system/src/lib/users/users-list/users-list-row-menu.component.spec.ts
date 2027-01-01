import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { AuthService, UserService } from '@dasch-swiss/vre/core/session';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { of } from 'rxjs';
import { UsersTabService } from '../users-tab.service';
import { UsersListRowMenuComponent } from './users-list-row-menu.component';

describe('UsersListRowMenuComponent', () => {
  const me = { id: 'http://rdfh.ch/users/me', username: 'me' } as ReadUser;
  const other = { id: 'http://rdfh.ch/users/other', username: 'other' } as ReadUser;

  const setup = () => {
    const authService = { logout: jest.fn() };
    const router = { navigate: jest.fn().mockResolvedValue(true) };
    const userService = { currentUser: me, reloadUser: jest.fn().mockReturnValue(of(me)) };
    const usersTabService = { reloadUsers: jest.fn() };
    const component = new UsersListRowMenuComponent(
      authService as unknown as AuthService,
      {} as MatDialog,
      router as unknown as Router,
      userService as unknown as UserService,
      { afterConfirmation: () => of(true) } as unknown as DialogService,
      { updateSystemAdminMembership: () => of({}), delete: () => of({}) } as unknown as UserApiService,
      usersTabService as unknown as UsersTabService
    );
    return { component, authService, router, userService, usersTabService };
  };

  it("reloads the account and leaves the system administration after giving up one's own right", () => {
    const { component, router, userService, usersTabService } = setup();

    component.askToUpdateSystemAdminMembership(me, false);

    expect(userService.reloadUser).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith([RouteConstants.home]);
    expect(usersTabService.reloadUsers).not.toHaveBeenCalled();
  });

  it("reloads the list after a change of someone else's right", () => {
    const { component, router, userService, usersTabService } = setup();

    component.askToUpdateSystemAdminMembership(other, false);

    expect(usersTabService.reloadUsers).toHaveBeenCalledTimes(1);
    expect(userService.reloadUser).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it("goes to the home page and signs out there after suspending one's own account", async () => {
    const { component, authService, router, usersTabService } = setup();

    component.askToDeactivateUser(me.username, me.id);

    expect(router.navigate).toHaveBeenCalledWith([RouteConstants.home]);
    expect(authService.logout).not.toHaveBeenCalled();
    await Promise.resolve();
    expect(authService.logout).toHaveBeenCalledTimes(1);
    expect(usersTabService.reloadUsers).not.toHaveBeenCalled();
  });

  it("reloads the list and stays signed in after suspending someone else's account", () => {
    const { component, authService, usersTabService } = setup();

    component.askToDeactivateUser(other.username, other.id);

    expect(usersTabService.reloadUsers).toHaveBeenCalledTimes(1);
    expect(authService.logout).not.toHaveBeenCalled();
  });
});
