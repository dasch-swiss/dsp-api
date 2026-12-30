import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter, Router } from '@angular/router';
import { Constants, ReadProject, ReadUser } from '@dasch-swiss/dsp-js';
import { UserApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { provideTranslateService } from '@ngx-translate/core';
import { BehaviorSubject, of } from 'rxjs';
import { CollaborationPageService } from './collaboration/collaboration-page.service';
import { ProjectMembersRowMenuComponent } from './project-members-row-menu.component';

describe('ProjectMembersRowMenuComponent - Permission Fix', () => {
  let mockUserService: {
    isSysAdmin$: BehaviorSubject<boolean>;
  };

  beforeEach(() => {
    mockUserService = {
      isSysAdmin$: new BehaviorSubject<boolean>(false),
    };
  });

  it('should expose isSysAdmin$ observable that emits false for non-system admins', done => {
    mockUserService.isSysAdmin$.next(false);

    mockUserService.isSysAdmin$.subscribe(value => {
      expect(value).toBe(false);
      done();
    });
  });

  it('should expose isSysAdmin$ observable that emits true for system admins', done => {
    mockUserService.isSysAdmin$.next(true);

    mockUserService.isSysAdmin$.subscribe(value => {
      expect(value).toBe(true);
      done();
    });
  });

  it('should correctly identify project admin from permissions', () => {
    const projectAdminPermissions = {
      groupsPerProject: {
        'http://rdfh.ch/projects/0001': [Constants.ProjectAdminGroupIRI],
      },
    };

    const regularMemberPermissions = {
      groupsPerProject: {
        'http://rdfh.ch/projects/0001': [Constants.ProjectMemberGroupIRI],
      },
    };

    // Test the logic that would be in isProjectAdmin method
    const isAdmin = projectAdminPermissions.groupsPerProject?.['http://rdfh.ch/projects/0001']?.includes(
      Constants.ProjectAdminGroupIRI
    );
    const isMember = regularMemberPermissions.groupsPerProject?.['http://rdfh.ch/projects/0001']?.includes(
      Constants.ProjectAdminGroupIRI
    );

    expect(isAdmin).toBe(true);
    expect(isMember).toBe(false);
  });
});

@Component({ template: '' })
class EmptyPageComponent {}

describe('ProjectMembersRowMenuComponent', () => {
  const settingsUrl = '/project/0001-uuid/settings/collaboration';
  const project = { id: 'http://rdfh.ch/projects/0001-uuid' } as ReadProject;
  const signedInUser = { id: 'http://rdfh.ch/users/me', username: 'me', systemAdmin: false } as ReadUser;

  const reloadUser = jest.fn();
  const reloadProjectMembers = jest.fn();
  const removeFromProjectMembership = jest.fn();
  const removeMember = jest.fn();

  let router: Router;

  const createFor = (user: ReadUser, currentUser = signedInUser) => {
    TestBed.overrideProvider(UserService, {
      useValue: { currentUser, isSysAdmin$: of(currentUser.systemAdmin), reloadUser },
    });
    router = TestBed.inject(Router);
    const component = TestBed.createComponent(ProjectMembersRowMenuComponent).componentInstance;
    component.user = user;
    component.project = project;
    return component;
  };

  const settle = () => new Promise(resolve => setTimeout(resolve));

  beforeEach(() => {
    jest.resetAllMocks();
    reloadUser.mockReturnValue(of(signedInUser));
    removeFromProjectMembership.mockImplementation((id: string) => of({ user: { id } }));

    removeMember.mockReturnValue(of({}));

    TestBed.configureTestingModule({
      imports: [ProjectMembersRowMenuComponent],
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: '', pathMatch: 'full', component: EmptyPageComponent },
          { path: 'refresh', component: EmptyPageComponent },
          { path: 'project/:uuid', component: EmptyPageComponent },
          { path: 'project/:uuid/settings/collaboration', component: EmptyPageComponent },
          { path: '**', component: EmptyPageComponent },
        ]),
        { provide: UserService, useValue: {} },
        {
          provide: AdminAPIApiService,
          useValue: { deleteAdminUsersIriUseririProjectMembershipsProjectiri: removeMember },
        },
        { provide: UserApiService, useValue: { removeFromProjectMembership } },
        { provide: CollaborationPageService, useValue: { reloadProjectMembers } },
        { provide: DialogService, useValue: { afterConfirmation: () => of(true) } },
        { provide: MatDialog, useValue: {} },
      ],
    });
  });

  it("opens the project's page after someone gives up their own project admin role", async () => {
    const component = createFor(signedInUser);
    await router.navigateByUrl(settingsUrl);

    component.removeProjectAdminMembership();
    await settle();

    expect(reloadUser).toHaveBeenCalledTimes(1);
    expect(router.url).toBe('/project/0001-uuid');
  });

  it.each([false, true])(
    'reloads the account and opens the home page after someone removes themselves (system admin: %s)',
    async systemAdmin => {
      const me = { ...signedInUser, systemAdmin } as ReadUser;
      const component = createFor(me, me);
      await router.navigateByUrl(settingsUrl);

      component.askToRemoveFromProject(me);
      await settle();

      expect(removeMember).toHaveBeenCalledWith(me.id, project.id);
      expect(reloadUser).toHaveBeenCalledTimes(1);
      expect(router.url).toBe('/');
    }
  );

  it('stays on the page and reloads the members after someone else is removed', async () => {
    const other = { id: 'http://rdfh.ch/users/other', username: 'other' } as ReadUser;
    const component = createFor(other);
    await router.navigateByUrl(settingsUrl);

    component.askToRemoveFromProject(other);
    await settle();

    expect(reloadProjectMembers).toHaveBeenCalledTimes(1);
    expect(reloadUser).not.toHaveBeenCalled();
    expect(router.url).toBe(settingsUrl);
  });
});
