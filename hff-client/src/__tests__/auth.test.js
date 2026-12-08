import authReducer, { loggedIn, loggedOut, sessionReady } from 'store/auth';

describe('auth reducer', () => {
  it('starts loading until the session check finishes', () => {
    const initial = authReducer(undefined, { type: '@@INIT' });
    expect(initial.status).toBe('loading');
    expect(authReducer(initial, sessionReady(null))).toEqual({ status: 'ready', user: null });
  });

  it('stores the user on login and clears it on logout', () => {
    const user = { id: 'u1', role: 'CUSTOMER' };
    const state = authReducer(undefined, loggedIn(user));
    expect(state.user).toBe(user);
    expect(authReducer(state, loggedOut()).user).toBeNull();
  });
});
