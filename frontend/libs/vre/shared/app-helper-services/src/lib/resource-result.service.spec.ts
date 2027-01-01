import { ResourceResultService } from './resource-result.service';

describe('ResourceResultService', () => {
  let service: ResourceResultService;

  beforeEach(() => {
    service = new ResourceResultService();
  });

  describe('refresh state (DEV-7466)', () => {
    it('DoesNotCountAViewsFirstLoadAsARefresh', () => {
      service.markLoading();

      expect(service.isRefreshing()).toBe(false);
    });

    it('CountsALoadOnceResultsAreOnScreenAsARefresh', () => {
      service.markLoading();
      service.markLoaded();

      service.markLoading();

      expect(service.isRefreshing()).toBe(true);
    });

    it('EndsTheRefreshWhenTheNewResultsArrive', () => {
      service.markLoaded();
      service.markLoading();

      service.markLoaded();

      expect(service.isRefreshing()).toBe(false);
    });

    it('EndsTheRefreshWhenTheLoadFails', () => {
      service.markLoaded();
      service.markLoading();

      service.markFailed();

      expect(service.isRefreshing()).toBe(false);
    });

    it('TreatsTheNextLoadAsAFirstOneAfterAReset', () => {
      service.markLoaded();
      service.markLoading();

      service.resetLoading();
      service.markLoading();

      expect(service.isRefreshing()).toBe(false);
    });
  });

  describe('leavePagePastTheEnd', () => {
    const pagesFrom = (start: number) => {
      service.updatePageIndex(start);
      const pages: number[] = [];
      service.pageIndex$.subscribe(page => pages.push(page));
      return pages;
    };

    it('goes to the last page when the page on screen no longer exists', () => {
      const pages = pagesFrom(2);

      expect(service.leavePagePastTheEnd(2, 50)).toBe(true);
      expect(pages).toEqual([2, 1]);
    });

    it('goes to the first page when nothing is left', () => {
      const pages = pagesFrom(1);

      expect(service.leavePagePastTheEnd(1, 0)).toBe(true);
      expect(pages).toEqual([1, 0]);
    });

    it.each([
      ['the page exists', 1, 26],
      ['the first page is empty', 0, 0],
      ['the total is unknown', 3, null],
    ])('stays when %s', (_, page, total) => {
      const pages = pagesFrom(page);

      expect(service.leavePagePastTheEnd(page, total)).toBe(false);
      expect(pages).toEqual([page]);
    });
  });
});
