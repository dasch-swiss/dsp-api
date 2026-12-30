import { AdminAPIApiService, Project } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { AllProjectsService } from '@dasch-swiss/vre/pages/user-settings/user';
import { of } from 'rxjs';
import { MembershipComponent } from './membership.component';

describe('MembershipComponent', () => {
  const me = 'http://rdfh.ch/users/me';
  const project = { id: 'http://rdfh.ch/projects/0001' } as unknown as Project;

  it.each([
    [me, 2],
    ['http://rdfh.ch/users/other', 0],
  ])('after adding and removing %s, reloads the account of the signed-in person %i times', (userId, reloads) => {
    const reloadUser = jest.fn().mockReturnValue(of({}));
    const component = new MembershipComponent(
      {
        postAdminUsersIriUseririProjectMembershipsProjectiri: () => of({}),
        deleteAdminUsersIriUseririProjectMembershipsProjectiri: () => of({}),
      } as unknown as AdminAPIApiService,
      {} as AllProjectsService,
      { currentUser: { id: me }, reloadUser } as unknown as UserService
    );
    component.userId = userId;

    component.addToProject('http://rdfh.ch/projects/0001');
    component.removeFromProject(project);

    expect(reloadUser).toHaveBeenCalledTimes(reloads);
  });
});
