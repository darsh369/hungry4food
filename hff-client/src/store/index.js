import { applyMiddleware, combineReducers, createStore } from 'redux';
import { thunk } from 'redux-thunk';
import authReducer, { loggedIn, loggedOut } from './auth';
import cartReducer, { emptyCart } from './cart';
import { setSessionChangeHandler } from 'api/client';

const CART_KEY = 'hff_cart';

const loadCart = () => {
  try {
    const saved = JSON.parse(window.localStorage.getItem(CART_KEY));
    return saved && saved.items ? saved : emptyCart;
  } catch {
    return emptyCart;
  }
};

export const rootReducer = combineReducers({ auth: authReducer, cart: cartReducer });

export const makeStore = (preloaded) => {
  const store = createStore(rootReducer, preloaded ?? { cart: loadCart() }, applyMiddleware(thunk));

  // Persist only the cart. Tokens are never written to storage.
  let lastCart = store.getState().cart;
  store.subscribe(() => {
    const { cart } = store.getState();
    if (cart !== lastCart) {
      lastCart = cart;
      try {
        window.localStorage.setItem(CART_KEY, JSON.stringify(cart));
      } catch {
        // storage full or blocked - the cart still works for this tab
      }
    }
  });

  // Keep the store in step with silent token refreshes done by the API client.
  setSessionChangeHandler((session) => {
    if (session) store.dispatch(loggedIn(session.user));
    else store.dispatch(loggedOut());
  });

  return store;
};
