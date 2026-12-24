import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, beforeEach, vi } from 'vitest';

afterEach(cleanup);

// jsdom has no media queries, no modal dialogs and no layout. These are the smallest stand-ins.
vi.stubGlobal('matchMedia', () => ({ matches: false, addEventListener: () => undefined }));

HTMLDialogElement.prototype.showModal = function showModal() {
  this.open = true;
};
HTMLDialogElement.prototype.close = function close() {
  this.open = false;
};

// Each copy of a module is a tab. A test must not hear the tabs that the tests before it left open.
beforeEach(() => {
  const tabs = new Set<EventTarget>();
  class Channel extends EventTarget {
    constructor() {
      super();
      tabs.add(this);
    }
    postMessage(data: unknown) {
      for (const tab of tabs) if (tab !== this) tab.dispatchEvent(new MessageEvent('message', { data }));
    }
  }
  vi.stubGlobal('BroadcastChannel', Channel);
});
