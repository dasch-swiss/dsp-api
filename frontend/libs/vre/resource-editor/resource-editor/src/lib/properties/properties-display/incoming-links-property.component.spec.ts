import { KnoraApiConnection, ReadResource } from '@dasch-swiss/dsp-js';
import { of, Subject } from 'rxjs';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { IncomingLinksPropertyComponent } from './incoming-links-property.component';

describe('IncomingLinksPropertyComponent', () => {
  const links = (count: number) =>
    of({
      resources: Array.from({ length: count }, (_, i) => ({ id: `http://rdfh.ch/0854/link-${i}`, label: `${i}` })),
      mayHaveMoreResults: false,
    });

  it('reads the links again when a resource that points here is gone', () => {
    const doSearchIncomingLinks = jest.fn().mockReturnValue(links(26));
    const gone = new Subject<void>();
    const component = new IncomingLinksPropertyComponent(
      { v2: { search: { doSearchIncomingLinks } } } as unknown as KnoraApiConnection,
      { incomingResourceGone$: gone } as unknown as ResourceFetcherService
    );
    component.resource = { id: 'http://rdfh.ch/0854/shown' } as ReadResource;
    component.ngOnInit();
    const shown: number[] = [];
    component.incomingLinks$.subscribe(all => shown.push(all.length));
    component.pageChanged(1);
    doSearchIncomingLinks.mockReturnValue(links(25));

    gone.next();

    expect(shown).toEqual([26, 25]);
    expect(component.pageIndex).toBe(0);
  });
});
