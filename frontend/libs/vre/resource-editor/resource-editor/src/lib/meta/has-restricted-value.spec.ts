import { ReadResource, ReadValue } from '@dasch-swiss/dsp-js';
import { hasRestrictedValue } from './has-restricted-value';

describe('hasRestrictedValue', () => {
  const resourceWith = (resourcePermission: string, valuePermissions: Record<string, string[]>): ReadResource => {
    const res = new ReadResource();
    res.userHasPermission = resourcePermission;
    res.properties = Object.fromEntries(
      Object.entries(valuePermissions).map(([property, permissions]) => [
        property,
        permissions.map(userHasPermission => ({ userHasPermission }) as ReadValue),
      ])
    );
    return res;
  };

  it('returns true when one value of several is restricted (RV)', () => {
    expect(hasRestrictedValue(resourceWith('V', { title: ['V'], file: ['RV'] }))).toBe(true);
  });

  it('returns true for a restricted value on a resource the user may change', () => {
    expect(hasRestrictedValue(resourceWith('CR', { file: ['RV'] }))).toBe(true);
  });

  it('returns false when the resource is restricted (RV) but none of its values is', () => {
    expect(hasRestrictedValue(resourceWith('RV', { title: ['V'], comment: ['M', 'V'] }))).toBe(false);
  });

  it('returns false for a resource without values, such as one whose only value is withheld', () => {
    expect(hasRestrictedValue(resourceWith('RV', {}))).toBe(false);
  });
});
