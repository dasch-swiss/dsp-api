import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatSelectHarness } from '@angular/material/select/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { Constants, ReadUser } from '@dasch-swiss/dsp-js';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { CollaborationPageService } from '../collaboration-page.service';
import { SelectGroupComponent } from './select-group.component';

describe('SelectGroupComponent', () => {
  const userIri = 'http://rdfh.ch/users/member';
  const thisProject = 'http://rdfh.ch/projects/0001';
  const otherProject = 'http://rdfh.ch/projects/0002';
  const editors = 'http://rdfh.ch/groups/0001/editors';
  const readers = 'http://rdfh.ch/groups/0001/readers';
  const otherGroups = ['http://rdfh.ch/groups/0002/one', 'http://rdfh.ch/groups/0002/two'];

  const addToGroup = jest.fn();
  const removeFromGroup = jest.fn();
  const reloadProjectMembers = jest.fn();

  let fixture: ComponentFixture<SelectGroupComponent>;
  let loader: HarnessLoader;

  const render = async (groupsHere: string[] | undefined, groupsElsewhere: string[]) => {
    const groupsPerProject: Record<string, string[]> = {
      [otherProject]: [Constants.ProjectMemberGroupIRI, ...groupsElsewhere],
    };
    if (groupsHere) groupsPerProject[thisProject] = groupsHere;

    fixture = TestBed.createComponent(SelectGroupComponent);
    fixture.componentRef.setInput('projectId', thisProject);
    fixture.componentRef.setInput('user', {
      id: userIri,
      status: true,
      groups: [...(groupsHere ?? []), ...groupsElsewhere]
        .filter(id => id.startsWith('http://rdfh.ch/groups/'))
        .map(id => ({ id })),
      permissions: { groupsPerProject },
    } as unknown as ReadUser);
    loader = TestbedHarnessEnvironment.loader(fixture);
    return loader.getHarness(MatSelectHarness);
  };

  beforeEach(() => {
    jest.resetAllMocks();
    addToGroup.mockReturnValue(of({}));
    removeFromGroup.mockReturnValue(of({}));

    TestBed.configureTestingModule({
      imports: [SelectGroupComponent, NoopAnimationsModule],
      providers: [
        provideTranslateService(),
        {
          provide: AdminAPIApiService,
          useValue: {
            postAdminUsersIriUseririGroupMembershipsGroupiri: addToGroup,
            deleteAdminUsersIriUseririGroupMembershipsGroupiri: removeFromGroup,
          },
        },
        {
          provide: CollaborationPageService,
          useValue: {
            groups$: of([
              { id: editors, name: 'Editors' },
              { id: readers, name: 'Readers' },
            ]),
            reloadProjectMembers,
          },
        },
      ],
    });
  });

  it.each([0, 1, 2])(
    'adds the person to the ticked group, and to no other, when they are in %i groups of another project',
    async elsewhere => {
      const select = await render([Constants.ProjectMemberGroupIRI], otherGroups.slice(0, elsewhere));

      await select.open();
      await select.clickOptions({ text: 'Editors' });

      expect(addToGroup.mock.calls).toEqual([[userIri, editors]]);
      expect(removeFromGroup).not.toHaveBeenCalled();
      expect(reloadProjectMembers).toHaveBeenCalledTimes(1);
    }
  );

  it.each([0, 1, 2])(
    'removes the person from the unticked group only, when they are in %i groups of another project',
    async elsewhere => {
      const select = await render(
        [Constants.ProjectMemberGroupIRI, Constants.ProjectAdminGroupIRI, editors, readers],
        otherGroups.slice(0, elsewhere)
      );

      await select.open();
      await select.clickOptions({ text: 'Editors' });

      expect(removeFromGroup.mock.calls).toEqual([[userIri, editors]]);
      expect(addToGroup).not.toHaveBeenCalled();
      expect(reloadProjectMembers).toHaveBeenCalledTimes(1);
    }
  );

  it('adds the person to each group when two are ticked before the members are reloaded', async () => {
    const select = await render(undefined, otherGroups);

    await select.open();
    await select.clickOptions({ text: 'Editors' });
    await select.clickOptions({ text: 'Readers' });

    expect(addToGroup.mock.calls).toEqual([
      [userIri, editors],
      [userIri, readers],
    ]);
    expect(removeFromGroup).not.toHaveBeenCalled();
  });

  it('reloads the members when the change is refused, so that the ticks show the stored groups', async () => {
    addToGroup.mockReturnValue(throwError(() => new Error('refused')));
    const select = await render([], []);

    await select.open();
    await select.clickOptions({ text: 'Editors' });

    expect(reloadProjectMembers).toHaveBeenCalledTimes(1);
  });
});
