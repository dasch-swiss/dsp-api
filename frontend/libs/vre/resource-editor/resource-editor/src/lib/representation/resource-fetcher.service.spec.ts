import { Constants, ReadResource } from '@dasch-swiss/dsp-js';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { NEVER } from 'rxjs';
import { ResourceFetcherService } from './resource-fetcher.service';

describe('ResourceFetcherService', () => {
  const shown = 'http://rdfh.ch/0854/shown';
  const resource = (id: string) => ({ id, type: 'http://example.org/Thing' }) as ReadResource;

  const setup = () => {
    const getResource = jest.fn().mockReturnValue(NEVER);
    const service = new ResourceFetcherService({ v2: { res: { getResource } } } as any, {} as any, {} as any);
    service.prime({ res: { id: shown } } as DspResource);
    const erased = jest.fn();
    service.erased$.subscribe(erased);
    const incomingGone = jest.fn();
    service.incomingResourceGone$.subscribe(incomingGone);
    return { service, getResource, erased, incomingGone };
  };

  it('announces that the shown resource is gone instead of requesting it again', () => {
    const { service, getResource, erased } = setup();

    service.resourceErased(resource(shown));

    expect(erased).toHaveBeenCalledTimes(1);
    expect(getResource).not.toHaveBeenCalled();
  });

  it('reads the shown resource again when another one on its page was erased', () => {
    const { service, getResource, erased, incomingGone } = setup();

    service.resourceErased(resource('http://rdfh.ch/0854/region'));

    expect(getResource).toHaveBeenCalledWith(shown, undefined);
    expect(erased).not.toHaveBeenCalled();
    expect(incomingGone).toHaveBeenCalledTimes(1);
    expect(incomingGone).toHaveBeenCalledWith(resource('http://rdfh.ch/0854/region'));
  });

  it('reads the shown resource again when it was deleted', () => {
    const { service, getResource, incomingGone } = setup();

    service.resourceDeleted(resource(shown));

    expect(getResource).toHaveBeenCalledWith(shown, undefined);
    expect(incomingGone).not.toHaveBeenCalled();
  });

  it('announces that another resource on the page was deleted', () => {
    const { service, getResource, incomingGone } = setup();

    service.resourceDeleted(resource('http://rdfh.ch/0854/page'));

    expect(getResource).toHaveBeenCalledWith(shown, undefined);
    expect(incomingGone).toHaveBeenCalledTimes(1);
    expect(incomingGone).toHaveBeenCalledWith(
      expect.objectContaining({ id: 'http://rdfh.ch/0854/page', type: Constants.DeletedResource })
    );
  });

  it('passes a resource on that was erased in a dialog', () => {
    const { service, getResource, incomingGone } = setup();
    const linked = resource('http://rdfh.ch/0854/linked');

    service.linkedResourceDeleted(linked);

    expect(incomingGone).toHaveBeenCalledTimes(1);
    expect(incomingGone).toHaveBeenCalledWith(linked);
    expect(getResource).toHaveBeenCalledWith(shown, undefined);
  });

  describe('when the shown resource itself was removed in a dialog opened from it', () => {
    const removeInDialog = (type: string) => {
      const result = setup();
      result.service.linkedResourceDeleted({ id: shown, type } as ReadResource);
      expect(result.incomingGone).not.toHaveBeenCalled();
      return result;
    };

    it('announces that it is gone when it was erased', () => {
      const { getResource, erased } = removeInDialog('http://example.org/Thing');

      expect(erased).toHaveBeenCalledTimes(1);
      expect(getResource).not.toHaveBeenCalled();
    });

    it('reads it again when it was deleted', () => {
      const { getResource, erased } = removeInDialog(Constants.DeletedResource);

      expect(getResource).toHaveBeenCalledWith(shown, undefined);
      expect(erased).not.toHaveBeenCalled();
    });
  });
});
