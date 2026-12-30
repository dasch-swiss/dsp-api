import { Location } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { ProjectApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { of, Subject } from 'rxjs';
import { CreateProjectFormPageComponent } from './create-project-form-page.component';
import { ProjectForm } from './project-form.type';

describe('CreateProjectFormPageComponent.submitForm', () => {
  const userIri = 'http://rdfh.ch/users/me';
  const projectIri = 'http://rdfh.ch/projects/new-uuid';
  const projectPage = [RouteConstants.projectRelative, 'new-uuid'];

  let joined: Subject<unknown>;
  let reloaded: Subject<unknown>;
  let join: jest.Mock;
  let reloadUser: jest.Mock;
  let navigate: jest.Mock;

  const submit = (queryParams: Record<string, unknown>) => {
    const component = new CreateProjectFormPageComponent(
      { postAdminUsersIriUseririProjectMembershipsProjectiri: join } as unknown as AdminAPIApiService,
      {} as Location,
      { create: () => of({ project: { id: projectIri } }) } as unknown as ProjectApiService,
      { snapshot: { queryParams } } as unknown as ActivatedRoute,
      { navigate } as unknown as Router,
      { currentUser: { id: userIri }, reloadUser } as unknown as UserService
    );
    component.form = { getRawValue: () => ({}) } as unknown as ProjectForm;
    component.submitForm();
    return component;
  };

  beforeEach(() => {
    joined = new Subject();
    reloaded = new Subject();
    join = jest.fn().mockReturnValue(joined);
    reloadUser = jest.fn().mockReturnValue(reloaded);
    navigate = jest.fn();
  });

  it('opens the project once the creator has joined and their account is reloaded', () => {
    const component = submit({ [RouteConstants.assignCurrentUser]: true });
    expect(join).toHaveBeenCalledWith(userIri, projectIri);
    expect(reloadUser).not.toHaveBeenCalled();

    joined.next({});
    joined.complete();
    expect(reloadUser).toHaveBeenCalledTimes(1);
    expect(navigate).not.toHaveBeenCalled();
    expect(component.loading).toBe(true);

    reloaded.next({});
    reloaded.complete();
    expect(navigate).toHaveBeenCalledWith(projectPage);
    expect(component.loading).toBe(false);
  });

  it('opens the project at once when the creator does not join', () => {
    submit({});

    expect(join).not.toHaveBeenCalled();
    expect(reloadUser).not.toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledWith(projectPage);
  });

  it('still opens the created project when joining it fails', () => {
    jest.useFakeTimers();
    submit({ [RouteConstants.assignCurrentUser]: true });

    joined.error(new Error('refused'));

    expect(navigate).toHaveBeenCalledWith(projectPage);
    expect(() => jest.runAllTimers()).toThrow('refused');
    jest.useRealTimers();
  });
});
