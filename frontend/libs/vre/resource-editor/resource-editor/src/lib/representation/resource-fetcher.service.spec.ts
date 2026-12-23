import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { NEVER } from 'rxjs';
import { ResourceFetcherService } from './resource-fetcher.service';

describe('ResourceFetcherService.resourceErased', () => {
  const shown = 'http://rdfh.ch/0854/shown';

  const setup = () => {
    const getResource = jest.fn().mockReturnValue(NEVER);
    const service = new ResourceFetcherService({ v2: { res: { getResource } } } as any, {} as any, {} as any);
    service.prime({ res: { id: shown } } as DspResource);
    const erased = jest.fn();
    service.erased$.subscribe(erased);
    return { service, getResource, erased };
  };

  it('announces that the shown resource is gone instead of requesting it again', () => {
    const { service, getResource, erased } = setup();

    service.resourceErased(shown);

    expect(erased).toHaveBeenCalledTimes(1);
    expect(getResource).not.toHaveBeenCalled();
  });

  it('reads the shown resource again when another one on its page was erased', () => {
    const { service, getResource, erased } = setup();

    service.resourceErased('http://rdfh.ch/0854/region');

    expect(getResource).toHaveBeenCalledWith(shown, undefined);
    expect(erased).not.toHaveBeenCalled();
  });
});
