import { createHash } from 'node:crypto';
import { TestBed } from '@angular/core/testing';
import { KnoraApiConnection, ReadUser } from '@dasch-swiss/dsp-js';
import { GrafanaFaroService } from '@dasch-swiss/vre/3rd-party-services/analytics';
import { EduIdApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { LocalizationService } from '@dasch-swiss/vre/shared/app-helper-services';
import { createMockLocalizationService } from '@dasch-swiss/vre/shared/app-helper-services/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { AccessTokenService } from './access-token.service';
import { AuthService, EduIdSignInNotStartedError } from './auth.service';
import { UserService } from './user.service';

// Test constants
const TEST_CONSTANTS = {
  EMAIL: 'test@example.com',
  USERNAME: 'testuser',
  PASSWORD: 'password',
  WRONG_PASSWORD: 'wrongpassword',
  JWT_TOKEN: 'mock-jwt-token',
  USER_LANG: 'en',
  USER_IRI: 'http://rdf.dasch.swiss/users/test-user',
  INVALID_CREDENTIALS_KEY: 'core.auth.invalidCredentials',
  INVALID_CREDENTIALS_MESSAGE: 'Invalid credentials',
} as const;

// Test data factory
function createMockUser(overrides?: Partial<ReadUser>): ReadUser {
  return {
    id: TEST_CONSTANTS.USER_IRI,
    username: TEST_CONSTANTS.USERNAME,
    email: TEST_CONSTANTS.EMAIL,
    givenName: 'Test',
    familyName: 'User',
    status: true,
    lang: TEST_CONSTANTS.USER_LANG,
    password: '',
    projects: [],
    groups: [],
    permissions: {
      groupsPerProject: {},
    },
    ...overrides,
  } as ReadUser;
}

// Helper to intercept the page reload triggered by login$() and logout().
// jsdom >=26 makes `window.location` and its members [LegacyUnforgeable]
// (non-configurable + non-writable), so they cannot be mocked directly. AuthService
// wraps the reload in a `reloadPage()` seam that we spy on instead.
function mockWindowReload(service: AuthService): { reloadMock: jest.Mock; restore: () => void } {
  const reloadMock = jest.fn();
  const spy = jest.spyOn(service, 'reloadPage').mockImplementation(reloadMock);

  return {
    reloadMock,
    restore: () => spy.mockRestore(),
  };
}

describe('AuthService', () => {
  let service: AuthService;
  let mockUserService: jest.Mocked<Partial<UserService>>;
  let mockAccessTokenService: jest.Mocked<Partial<AccessTokenService>>;
  let mockDspApiConnection: jest.Mocked<Partial<KnoraApiConnection>>;
  let mockLocalizationService: Partial<LocalizationService>;
  let setLanguageSpy: jest.Mock<void, [string]>;
  let mockGrafanaFaro: jest.Mocked<Partial<GrafanaFaroService>>;
  let mockEduIdApiService: jest.Mocked<Partial<EduIdApiService>>;

  const mockUser = createMockUser();

  beforeEach(() => {
    mockUserService = {
      loadUser: jest.fn(),
      logout: jest.fn(),
    };

    mockAccessTokenService = {
      storeToken: jest.fn(),
      removeToken: jest.fn(),
      getAccessToken: jest.fn(),
      decodeAccessToken: jest.fn(),
    };

    mockDspApiConnection = {
      v2: {
        auth: {
          checkCredentials: jest.fn(),
          login: jest.fn(),
          logout: jest.fn(),
        },
        jsonWebToken: '',
      },
    } as unknown as jest.Mocked<KnoraApiConnection>;

    ({ service: mockLocalizationService, setLanguageSpy } = createMockLocalizationService('en'));

    mockGrafanaFaro = {
      trackEvent: jest.fn(),
      trackError: jest.fn(),
      setUser: jest.fn(),
      removeUser: jest.fn(),
    };

    mockEduIdApiService = {
      exchangeCode: jest.fn(),
      loginUrl: jest.fn().mockReturnValue('https://api.example.com/oidc/login'),
    };

    TestBed.configureTestingModule({
      providers: [
        AuthService,
        { provide: UserService, useValue: mockUserService },
        { provide: AccessTokenService, useValue: mockAccessTokenService },
        { provide: DspApiConnectionToken, useValue: mockDspApiConnection },
        { provide: LocalizationService, useValue: mockLocalizationService },
        { provide: GrafanaFaroService, useValue: mockGrafanaFaro },
        { provide: EduIdApiService, useValue: mockEduIdApiService },
      ],
    });
    service = TestBed.inject(AuthService);
  });

  afterEach(() => {
    jest.clearAllMocks();
    sessionStorage.clear();
  });

  describe('initial state', () => {
    it('should be created', () => {
      expect(service).toBeTruthy();
    });
  });

  describe('afterSuccessfulLogin$()', () => {
    it('should store token and set JWT on connection', async () => {
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));

      await firstValueFrom(service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.EMAIL, 'email'));

      expect(mockDspApiConnection.v2!.jsonWebToken).toBe(TEST_CONSTANTS.JWT_TOKEN);
      expect(mockAccessTokenService.storeToken).toHaveBeenCalledWith(TEST_CONSTANTS.JWT_TOKEN);
    });

    it('should load user and set language preferences', async () => {
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));

      const user = await firstValueFrom(
        service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.EMAIL, 'email')
      );

      expect(mockUserService.loadUser).toHaveBeenCalledWith(TEST_CONSTANTS.EMAIL, 'email');
      expect(setLanguageSpy).toHaveBeenCalledWith(TEST_CONSTANTS.USER_LANG);
      expect(user).toEqual(mockUser);
    });

    it('should call Grafana Faro to track login event', async () => {
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));

      await firstValueFrom(service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.EMAIL, 'email'));

      expect(mockGrafanaFaro.trackEvent).toHaveBeenCalledWith('auth.login', { identifierType: 'email' });
      expect(mockGrafanaFaro.setUser).toHaveBeenCalledWith(TEST_CONSTANTS.USER_IRI);
    });

    it('should propagate user service errors', async () => {
      const error = new Error('User load failed');
      mockUserService.loadUser = jest.fn().mockReturnValue(throwError(() => error));

      await expect(
        firstValueFrom(service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.USERNAME, 'username'))
      ).rejects.toBe(error);
      expect(mockUserService.loadUser).toHaveBeenCalledWith(TEST_CONSTANTS.USERNAME, 'username');
    });

    it('should handle iri identifier type', async () => {
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));

      const user = await firstValueFrom(
        service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.USER_IRI, 'iri')
      );

      expect(mockUserService.loadUser).toHaveBeenCalledWith(TEST_CONSTANTS.USER_IRI, 'iri');
      expect(setLanguageSpy).toHaveBeenCalledWith(TEST_CONSTANTS.USER_LANG);
      expect(user).toEqual(mockUser);
    });

    it('should set language from user preferences', async () => {
      const germanUser = createMockUser({ lang: 'de' });
      mockUserService.loadUser = jest.fn().mockReturnValue(of(germanUser));

      await firstValueFrom(service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.EMAIL, 'email'));

      expect(setLanguageSpy).toHaveBeenCalledWith('de');
    });

    it('should not reload the page, as auto-login on startup would loop', async () => {
      const { reloadMock, restore } = mockWindowReload(service);
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));

      await firstValueFrom(service.afterSuccessfulLogin$(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.USER_IRI, 'iri'));

      expect(reloadMock).not.toHaveBeenCalled();
      restore();
    });
  });

  describe('afterLogout()', () => {
    it('should clear user state and remove tokens', () => {
      service.afterLogout();

      expect(mockUserService.logout).toHaveBeenCalled();
      expect(mockAccessTokenService.removeToken).toHaveBeenCalled();
    });

    it('should clear JWT token', () => {
      mockDspApiConnection.v2!.jsonWebToken = 'some-token';

      service.afterLogout();

      expect(mockDspApiConnection.v2!.jsonWebToken).toBe('');
    });
  });

  describe('login$()', () => {
    beforeEach(() => {
      mockDspApiConnection.v2!.auth!.login = jest
        .fn()
        .mockReturnValue(of({ body: { token: TEST_CONSTANTS.JWT_TOKEN } }));
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));
    });

    it('should log in via the API and complete authentication with the returned token', async () => {
      const { restore } = mockWindowReload(service);
      const afterLoginSpy = jest.spyOn(service, 'afterSuccessfulLogin$');

      await firstValueFrom(service.login$('username', TEST_CONSTANTS.USERNAME, TEST_CONSTANTS.PASSWORD));

      expect(mockDspApiConnection.v2!.auth!.login).toHaveBeenCalledWith(
        'username',
        TEST_CONSTANTS.USERNAME,
        TEST_CONSTANTS.PASSWORD
      );
      expect(afterLoginSpy).toHaveBeenCalledWith(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.USERNAME, 'username');
      restore();
    });

    it('should reload the page after a successful login', async () => {
      const { reloadMock, restore } = mockWindowReload(service);

      await firstValueFrom(service.login$('username', TEST_CONSTANTS.USERNAME, TEST_CONSTANTS.PASSWORD));

      expect(reloadMock).toHaveBeenCalledTimes(1);
      restore();
    });

    it('should not reload the page when the login fails', async () => {
      const { reloadMock, restore } = mockWindowReload(service);
      mockDspApiConnection.v2!.auth!.login = jest.fn().mockReturnValue(throwError(() => ({ status: 401 })));

      await expect(
        firstValueFrom(service.login$('username', TEST_CONSTANTS.USERNAME, TEST_CONSTANTS.WRONG_PASSWORD))
      ).rejects.toEqual({ status: 401 });

      expect(reloadMock).not.toHaveBeenCalled();
      restore();
    });
  });

  describe('logout()', () => {
    it('should call API logout, execute afterLogout, and reload page', () => {
      const { reloadMock, restore } = mockWindowReload(service);
      mockDspApiConnection.v2!.auth!.logout = jest.fn().mockReturnValue(of({}));
      const afterLogoutSpy = jest.spyOn(service, 'afterLogout');

      service.logout();

      expect(mockDspApiConnection.v2!.auth!.logout).toHaveBeenCalled();
      expect(afterLogoutSpy).toHaveBeenCalled();
      expect(reloadMock).toHaveBeenCalled();
      restore();
    });

    it('should handle API logout errors gracefully', () => {
      const { reloadMock, restore } = mockWindowReload(service);
      const logoutError = new Error('Logout failed');
      mockDspApiConnection.v2!.auth!.logout = jest.fn().mockReturnValue(throwError(() => logoutError));
      const afterLogoutSpy = jest.spyOn(service, 'afterLogout');

      service.logout();

      expect(mockDspApiConnection.v2!.auth!.logout).toHaveBeenCalled();
      expect(afterLogoutSpy).toHaveBeenCalled();
      expect(reloadMock).toHaveBeenCalled();
      restore();
    });
  });

  describe('startEduIdSignIn()', () => {
    beforeAll(() => {
      const subtle = {
        digest: (_algorithm: string, data: Uint8Array) => Promise.resolve(createHash('sha256').update(data).digest()),
      };
      Object.defineProperty(crypto, 'subtle', { value: subtle, configurable: true });
    });

    afterAll(() => {
      Reflect.deleteProperty(crypto, 'subtle');
    });

    it('should remember the current page and go to the API sign-in route', async () => {
      const navigateSpy = jest.spyOn(service, 'navigateTo').mockImplementation(() => undefined);

      await service.startEduIdSignIn();

      expect(sessionStorage.getItem('eduIdReturnPath')).toBe(window.location.pathname + window.location.search);
      expect(navigateSpy).toHaveBeenCalledWith('https://api.example.com/oidc/login');
    });

    it('should keep a fresh random verifier and bind the sign-in to its S256 hash', async () => {
      jest.spyOn(service, 'navigateTo').mockImplementation(() => undefined);

      await service.startEduIdSignIn();
      const first = sessionStorage.getItem('eduIdVerifier');
      await service.startEduIdSignIn();
      const second = sessionStorage.getItem('eduIdVerifier');

      expect(first).toMatch(/^[A-Za-z0-9_-]{43}$/);
      expect(second).not.toBe(first);
      expect(mockEduIdApiService.loginUrl).toHaveBeenLastCalledWith(
        createHash('sha256').update(second!).digest('base64url')
      );
    });

    it('should bind the sign-in to the S256 hash of the verifier as in RFC 7636', async () => {
      jest.spyOn(service, 'navigateTo').mockImplementation(() => undefined);
      const rfcVerifierBytes = [
        116, 24, 223, 180, 151, 153, 224, 37, 79, 250, 96, 125, 216, 173, 187, 186, 22, 212, 37, 77, 105, 214, 191, 240,
        91, 88, 5, 88, 83, 132, 141, 121,
      ];
      const randomSpy = jest.spyOn(crypto, 'getRandomValues').mockImplementation(array => {
        (array as Uint8Array).set(rfcVerifierBytes);
        return array;
      });

      await service.startEduIdSignIn();

      expect(sessionStorage.getItem('eduIdVerifier')).toBe('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk');
      expect(mockEduIdApiService.loginUrl).toHaveBeenCalledWith('E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM');
      randomSpy.mockRestore();
    });

    it('should keep no verifier when hashing it fails', async () => {
      const navigateSpy = jest.spyOn(service, 'navigateTo').mockImplementation(() => undefined);
      const digestSpy = jest.spyOn(crypto.subtle, 'digest').mockRejectedValueOnce(new Error('no SubtleCrypto'));

      await expect(service.startEduIdSignIn()).rejects.toThrow();

      expect(sessionStorage.getItem('eduIdVerifier')).toBeNull();
      expect(navigateSpy).not.toHaveBeenCalled();
      digestSpy.mockRestore();
    });

    it('should remember the home page instead of the callback page', async () => {
      jest.spyOn(service, 'navigateTo').mockImplementation(() => undefined);
      history.replaceState(null, '', '/auth/callback');

      await service.startEduIdSignIn();

      expect(sessionStorage.getItem('eduIdReturnPath')).toBe('/');
      history.replaceState(null, '', '/');
    });
  });

  describe('forgetEduIdVerifier()', () => {
    it('should remove the verifier of this tab', () => {
      sessionStorage.setItem('eduIdVerifier', 'dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk');

      service.forgetEduIdVerifier();

      expect(sessionStorage.getItem('eduIdVerifier')).toBeNull();
    });
  });

  describe('completeEduIdSignIn$()', () => {
    const EDU_ID_CODE = 'one-time-code';
    const EDU_ID_VERIFIER = 'dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk';
    let reloadToSpy: jest.SpyInstance;

    beforeEach(() => {
      sessionStorage.setItem('eduIdVerifier', EDU_ID_VERIFIER);
      reloadToSpy = jest.spyOn(service, 'reloadTo').mockImplementation(() => undefined);
      mockEduIdApiService.exchangeCode = jest.fn().mockReturnValue(of(TEST_CONSTANTS.JWT_TOKEN));
      mockAccessTokenService.decodeAccessToken = jest.fn().mockReturnValue({ sub: TEST_CONSTANTS.USER_IRI });
      mockUserService.loadUser = jest.fn().mockReturnValue(of(mockUser));
    });

    it('should exchange the code once and log in as the subject of the returned token', async () => {
      const afterLoginSpy = jest.spyOn(service, 'afterSuccessfulLogin$');

      await firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE));

      expect(mockEduIdApiService.exchangeCode).toHaveBeenCalledTimes(1);
      expect(mockEduIdApiService.exchangeCode).toHaveBeenCalledWith(EDU_ID_CODE, EDU_ID_VERIFIER);
      expect(mockAccessTokenService.decodeAccessToken).toHaveBeenCalledWith(TEST_CONSTANTS.JWT_TOKEN);
      expect(afterLoginSpy).toHaveBeenCalledWith(TEST_CONSTANTS.JWT_TOKEN, TEST_CONSTANTS.USER_IRI, 'iri');
    });

    it('should forget the verifier after a successful exchange', async () => {
      await firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE));

      expect(sessionStorage.getItem('eduIdVerifier')).toBeNull();
    });

    it('should fail without calling the API when this tab holds no verifier', async () => {
      sessionStorage.removeItem('eduIdVerifier');

      await expect(firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE))).rejects.toBeInstanceOf(
        EduIdSignInNotStartedError
      );

      expect(mockEduIdApiService.exchangeCode).not.toHaveBeenCalled();
      expect(mockAccessTokenService.storeToken).not.toHaveBeenCalled();
      expect(reloadToSpy).not.toHaveBeenCalled();
    });

    it('should return to the stored page and forget it', async () => {
      sessionStorage.setItem('eduIdReturnPath', '/project/abc?tab=data');

      await firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE));

      expect(reloadToSpy).toHaveBeenCalledWith('/project/abc?tab=data');
      expect(sessionStorage.getItem('eduIdReturnPath')).toBeNull();
    });

    it('should return to the home page when no page is stored', async () => {
      await firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE));

      expect(reloadToSpy).toHaveBeenCalledWith('/');
    });

    it.each([
      '//evil.example.com/x',
      '/\\evil.example.com/x',
      '/\t/evil.example.com/x',
      'https://evil.example.com/x',
      '///',
    ])(
      'should return to the home page instead of the stored value %s, which leaves the app or is no URL',
      async stored => {
        sessionStorage.setItem('eduIdReturnPath', stored);

        await firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE));

        expect(reloadToSpy).toHaveBeenCalledWith('/');
      }
    );

    it('should fail without logging in when the token has no subject', async () => {
      mockAccessTokenService.decodeAccessToken = jest.fn().mockReturnValue(null);

      await expect(firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE))).rejects.toThrow();

      expect(mockAccessTokenService.storeToken).not.toHaveBeenCalled();
      expect(reloadToSpy).not.toHaveBeenCalled();
    });

    it('should not reload when the code exchange fails', async () => {
      mockEduIdApiService.exchangeCode = jest.fn().mockReturnValue(throwError(() => ({ status: 400 })));

      await expect(firstValueFrom(service.completeEduIdSignIn$(EDU_ID_CODE))).rejects.toEqual({ status: 400 });

      expect(sessionStorage.getItem('eduIdVerifier')).toBeNull();
      expect(mockAccessTokenService.storeToken).not.toHaveBeenCalled();
      expect(reloadToSpy).not.toHaveBeenCalled();
    });
  });
});
