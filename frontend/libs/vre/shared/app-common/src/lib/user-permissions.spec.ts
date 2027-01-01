import { Constants, ReadUser } from '@dasch-swiss/dsp-js';
import { UserPermissions } from './user-permissions';

describe('UserPermissions', () => {
  const projectIri = 'http://rdfh.ch/projects/0001';

  const user = (partial: Partial<ReadUser>): ReadUser => Object.assign(new ReadUser(), partial);

  it('takes a user with systemAdmin true for a system admin, without any group membership', () => {
    const systemAdmin = user({ systemAdmin: true });

    expect(UserPermissions.hasSysAdminRights(systemAdmin)).toBe(true);
    expect(UserPermissions.hasProjectAdminRights(systemAdmin, projectIri)).toBe(true);
    expect(UserPermissions.hasProjectMemberRights(systemAdmin, projectIri)).toBe(true);
  });

  it.each([false, undefined])(
    'takes a user with systemAdmin %s for no system admin, even as a member of the SystemAdmin group',
    systemAdmin => {
      const groupMember = user({
        systemAdmin,
        permissions: {
          groupsPerProject: { [Constants.SystemProjectIRI]: [Constants.SystemAdminGroupIRI] },
        } as ReadUser['permissions'],
      });

      expect(UserPermissions.hasSysAdminRights(groupMember)).toBe(false);
      expect(UserPermissions.hasProjectAdminRights(groupMember, projectIri)).toBe(false);
    }
  );
});
