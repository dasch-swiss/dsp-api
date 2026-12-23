import { SimpleChange } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { PagerComponent } from './pager.component';

describe('PagerComponent', () => {
  const pagerOnThirdPage = () => {
    const pager = new PagerComponent({} as TranslateService);
    pager.numberOfAllResults = 60;
    pager.pageIndex = 2;
    return pager;
  };

  const totalChanges = (pager: PagerComponent) => {
    pager.numberOfAllResults = 59;
    pager.ngOnChanges({ numberOfAllResults: new SimpleChange(60, 59, false) });
  };

  it('starts again at the first page when the total changes and its host names no page', () => {
    const pager = pagerOnThirdPage();

    totalChanges(pager);

    expect(pager.pageIndex).toBe(0);
  });

  it('stays on the page its host names when the total changes', () => {
    const pager = pagerOnThirdPage();
    pager.currentPageIndex = 2;

    totalChanges(pager);

    expect(pager.pageIndex).toBe(2);
  });
});
