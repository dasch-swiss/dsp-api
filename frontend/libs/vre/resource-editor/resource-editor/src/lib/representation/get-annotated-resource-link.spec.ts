import { Constants, ReadLinkValue, ReadResource } from '@dasch-swiss/dsp-js';
import { getAnnotatedResourceLink } from './get-annotated-resource-link';

describe('getAnnotatedResourceLink', () => {
  const regionWith = (links: ReadLinkValue[] | undefined): ReadResource => {
    const res = new ReadResource();
    res.properties = links ? { [Constants.IsRegionOfValue]: links } : {};
    return res;
  };

  it('returns the link to the annotated resource', () => {
    const link = { linkedResourceIri: 'http://rdfh.ch/0001/image' } as ReadLinkValue;
    expect(getAnnotatedResourceLink(regionWith([link]), Constants.IsRegionOfValue)).toBe(link);
  });

  it('returns null when the link is left out, as dsp-api does for a resource the user may not see', () => {
    expect(getAnnotatedResourceLink(regionWith(undefined), Constants.IsRegionOfValue)).toBeNull();
  });
});
