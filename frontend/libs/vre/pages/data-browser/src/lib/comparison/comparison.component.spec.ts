import { TestBed } from '@angular/core/testing';
import { ReadResource } from '@dasch-swiss/dsp-js';
import { firstValueFrom } from 'rxjs';
import { ComparisonComponent } from './comparison.component';
import { MultipleViewerService } from './multiple-viewer.service';

describe('ComparisonComponent.onResourceDeleted', () => {
  const erased = { id: 'http://rdfh.ch/0854/erased' } as ReadResource;
  const kept = { id: 'http://rdfh.ch/0854/kept' } as ReadResource;

  const setup = () => {
    const selection = new MultipleViewerService();
    const component = TestBed.runInInjectionContext(() => new ComparisonComponent(selection));
    const gone = jest.fn();
    component.afterResourceDeleted.subscribe(gone);
    return { selection, component, gone };
  };

  it('takes the resource out of a multi-selection', async () => {
    const { selection, component, gone } = setup();
    selection.addResources([erased, kept]);

    component.onResourceDeleted(erased.id);

    expect(await firstValueFrom(selection.selectedResources$)).toEqual([kept]);
    expect(gone).toHaveBeenCalledTimes(1);
  });

  it('leaves a single shown resource in place, whose viewer says that it is gone', async () => {
    const { selection, component, gone } = setup();
    selection.selectOneResource(erased);

    component.onResourceDeleted(erased.id);

    expect(await firstValueFrom(selection.selectedResources$)).toEqual([erased]);
    expect(gone).toHaveBeenCalledTimes(1);
  });
});
