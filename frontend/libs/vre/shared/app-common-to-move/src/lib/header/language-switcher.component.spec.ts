import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { LocalizationService } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { TranslateService } from '@ngx-translate/core';
import { of, Subject, throwError } from 'rxjs';
import { LanguageSwitcherComponent } from './language-switcher.component';

describe('LanguageSwitcherComponent.selectLanguage', () => {
  const mockUser = { id: 'http://rdfh.ch/users/1', familyName: 'Doe', givenName: 'Jane', lang: 'en' } as any;

  let component: LanguageSwitcherComponent;
  let localization: { currentLanguage: string };
  let userService: { currentUser: typeof mockUser | null; updateLanguage: jest.Mock };
  let userApi: { updateBasicInformation: jest.Mock };
  let notification: { openSnackBar: jest.Mock };
  let translateService: { onLangChange: Subject<unknown>; instant: jest.Mock };

  beforeEach(() => {
    localization = { currentLanguage: 'en' };
    userService = { currentUser: { ...mockUser }, updateLanguage: jest.fn() };
    userApi = { updateBasicInformation: jest.fn().mockReturnValue(of({})) };
    notification = { openSnackBar: jest.fn() };
    translateService = { onLangChange: new Subject(), instant: jest.fn().mockReturnValue('localized snackbar') };

    component = new LanguageSwitcherComponent(
      localization as LocalizationService,
      userService as unknown as UserService,
      userApi as unknown as UserApiService,
      notification as unknown as NotificationService,
      translateService as unknown as TranslateService
    );
  });

  it('persists only the new language via updateBasicInformation for logged-in users', () => {
    component.selectLanguage('de');

    expect(userApi.updateBasicInformation).toHaveBeenCalledWith(mockUser.id, { lang: 'de' });
  });

  it('updates the language of the signed-in person once it is saved', () => {
    component.selectLanguage('fr');

    expect(userService.updateLanguage).toHaveBeenCalledWith('fr');
  });

  it('does not call the API for anonymous users', () => {
    userService.currentUser = null;

    component.selectLanguage('it');

    expect(userApi.updateBasicInformation).not.toHaveBeenCalled();
  });

  it('keeps the language of the signed-in person when saving fails', () => {
    userApi.updateBasicInformation.mockReturnValueOnce(throwError(() => new Error('network')));

    expect(() => component.selectLanguage('rm')).not.toThrow();

    expect(userService.updateLanguage).not.toHaveBeenCalled();
  });
});
