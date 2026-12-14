import { ReadLinkValue, ReadResource } from '@dasch-swiss/dsp-js';

/**
 * The link from a region or segment to the resource it annotates, or `null` when the user may not see that resource.
 *
 * Regions and segments require exactly one such link, and dsp-api leaves out a link value whose target the user
 * may not see, so a missing link means a hidden target.
 */
export function getAnnotatedResourceLink(resource: ReadResource, linkValueProperty: string): ReadLinkValue | null {
  return (resource.properties[linkValueProperty]?.[0] as ReadLinkValue | undefined) ?? null;
}
