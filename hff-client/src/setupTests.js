import '@testing-library/jest-dom';

// Ant Design uses matchMedia for responsive behaviour; jsdom doesn't provide it.
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: (query) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  }),
});

window.getComputedStyle = ((original) => (elt) => original(elt))(window.getComputedStyle);
