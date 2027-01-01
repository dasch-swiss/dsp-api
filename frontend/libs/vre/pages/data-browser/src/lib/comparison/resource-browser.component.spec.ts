import { SimpleChange } from '@angular/core';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { firstValueFrom } from 'rxjs';
import { MultipleViewerService } from './multiple-viewer.service';
import { ResourceBrowserComponent } from './resource-browser.component';

describe('ResourceBrowserComponent', () => {
  const [first, second, third] = ['first', 'second', 'third'].map(id => ({ id }) as ReadResource);

  const setup = () => {
    const selection = new MultipleViewerService();
    const browser = new ResourceBrowserComponent(selection);
    const show = (resources: ReadResource[]) => {
      browser.data = { resources, selectFirstResource: true };
      browser.ngOnChanges({ data: new SimpleChange(undefined, browser.data, false) });
    };
    const selected = () => firstValueFrom(selection.selectedResources$);
    show([first, second]);
    return { selection, browser, show, selected };
  };

  it('selects the first resource of new results', async () => {
    const { show, selected } = setup();

    show([third]);

    expect(await selected()).toEqual([third]);
  });

  it('keeps the viewer on a deleted resource while the results are refreshed', async () => {
    const { selection, browser, show, selected } = setup();
    selection.selectOneResource(second);
    const deleted = jest.fn();
    browser.afterResourceDeleted.subscribe(deleted);

    browser.onResourceDeleted();
    browser.ngOnChanges({ loading: new SimpleChange(false, true, false) });
    show([first]);

    expect(deleted).toHaveBeenCalledTimes(1);
    expect(deleted).toHaveBeenCalledWith({ viewerIsEmpty: false });
    expect(await selected()).toEqual([second]);
  });

  it('says that the viewer is empty when the deleted resource was the only one ticked', () => {
    const { selection, browser } = setup();
    selection.reset();
    const deleted = jest.fn();
    browser.afterResourceDeleted.subscribe(deleted);

    browser.onResourceDeleted();

    expect(deleted).toHaveBeenCalledWith({ viewerIsEmpty: true });
  });

  it('selects the first resource again with the results after that', async () => {
    const { browser, show, selected } = setup();
    browser.onResourceDeleted();
    show([second]);

    show([third]);

    expect(await selected()).toEqual([third]);
  });
});
