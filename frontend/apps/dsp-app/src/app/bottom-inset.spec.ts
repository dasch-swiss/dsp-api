import { BOTTOM_INSET_PROPERTY, trackBottomInset } from './bottom-inset';

describe('trackBottomInset', () => {
  let resize: () => void;
  let disconnect: jest.Mock;
  let notice: HTMLElement;
  let height: number;

  const inset = () => document.documentElement.style.getPropertyValue(BOTTOM_INSET_PROPERTY);

  beforeEach(() => {
    disconnect = jest.fn();
    (window as unknown as { ResizeObserver: unknown }).ResizeObserver = class {
      constructor(callback: () => void) {
        resize = callback;
      }
      observe = jest.fn();
      disconnect = disconnect;
    };
    height = 0;
    notice = document.createElement('rn-banner');
    notice.getBoundingClientRect = () => ({ height }) as DOMRect;
    document.body.appendChild(notice);
  });

  afterEach(() => {
    notice.remove();
    document.documentElement.style.removeProperty(BOTTOM_INSET_PROPERTY);
    delete (window as unknown as { ResizeObserver?: unknown }).ResizeObserver;
  });

  it('sets the inset to the height of the bottom notice and follows it', () => {
    trackBottomInset(document);
    expect(inset()).toBe('0px');

    height = 48;
    resize();
    expect(inset()).toBe('48px');
  });

  it('stops following the notice when told to', () => {
    trackBottomInset(document)();
    expect(disconnect).toHaveBeenCalledTimes(1);
  });

  it('leaves the inset unset when the page has no bottom notice', () => {
    notice.remove();
    trackBottomInset(document);
    expect(inset()).toBe('');
  });
});
