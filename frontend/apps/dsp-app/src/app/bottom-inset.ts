/** The CSS custom property that holds the height of the notice fixed to the bottom of the page. */
export const BOTTOM_INSET_PROPERTY = '--app-bottom-inset';

/**
 * Keeps {@link BOTTOM_INSET_PROPERTY} on the root element at the height of the ReleaseNotes banner (`rn-banner` in
 * `index.html`), which shows maintenance and release notices fixed across the bottom of the page. Elements fixed to
 * the bottom, such as `UpdateBannerComponent`, add the property to their offset, so they sit above the notice
 * instead of covering it. The banner is empty, and the property 0px, while there is no notice.
 *
 * Returns a function that stops tracking.
 */
export function trackBottomInset(document: Document): () => void {
  const notice = document.querySelector('rn-banner');
  const view = document.defaultView;
  if (!notice || !view || typeof view.ResizeObserver === 'undefined') {
    return () => {};
  }

  const update = () =>
    document.documentElement.style.setProperty(BOTTOM_INSET_PROPERTY, `${notice.getBoundingClientRect().height}px`);
  const observer = new view.ResizeObserver(update);
  observer.observe(notice);
  update();
  return () => observer.disconnect();
}
