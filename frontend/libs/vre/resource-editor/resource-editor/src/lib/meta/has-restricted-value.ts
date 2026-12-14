import { ReadResource } from '@dasch-swiss/dsp-js';

/**
 * Whether any of the resource's values is at the restricted-view level (RV) for the user.
 *
 * dsp-api restricts each value by its own permission, not the resource's, and leaves out a value the user may not
 * see at all, so that one cannot be detected here.
 */
export function hasRestrictedValue(resource: ReadResource): boolean {
  return Object.values(resource.properties).some(values => values.some(value => value.userHasPermission === 'RV'));
}
