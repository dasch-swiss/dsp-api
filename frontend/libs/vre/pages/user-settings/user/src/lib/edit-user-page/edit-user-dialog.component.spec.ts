import { FormControl, FormGroup } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { UserForm } from '@dasch-swiss/vre/shared/app-common-to-move';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { TranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { EditUserDialogComponent } from './edit-user-dialog.component';

describe('EditUserDialogComponent.updateUser', () => {
  const user = { id: 'http://rdfh.ch/users/1' } as ReadUser;

  const updateNames = (isOwnAccount: boolean) => {
    const dialogRef = { close: jest.fn() };
    const userService = { reloadUser: jest.fn().mockReturnValue(of(user)) };
    const component = new EditUserDialogComponent(
      dialogRef as unknown as MatDialogRef<EditUserDialogComponent>,
      { user, isOwnAccount },
      { openSnackBar: jest.fn() } as unknown as NotificationService,
      { instant: jest.fn() } as unknown as TranslateService,
      { updateBasicInformation: jest.fn().mockReturnValue(of({ user })) } as unknown as UserApiService,
      userService as unknown as UserService
    );
    component.afterFormInit(
      new FormGroup({
        username: new FormControl('jane'),
        email: new FormControl('jane@example.com'),
        givenName: new FormControl('Jane'),
        familyName: new FormControl('Newname'),
        lang: new FormControl('en'),
      }) as unknown as UserForm
    );
    component['updateUser']();
    return { dialogRef, userService };
  };

  it("reloads the signed-in person after a change of one's own name", () => {
    const { dialogRef, userService } = updateNames(true);

    expect(userService.reloadUser).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it("does not reload the signed-in person after a change of someone else's name", () => {
    const { dialogRef, userService } = updateNames(false);

    expect(userService.reloadUser).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });
});
