import * as authApi from 'api/auth';
import { refreshSession, setAccessToken } from 'api/client';

const SESSION_READY = 'auth/sessionReady';
const LOGGED_IN = 'auth/loggedIn';
const LOGGED_OUT = 'auth/loggedOut';

const initialState = { status: 'loading', user: null };

export default function authReducer(state = initialState, action) {
  switch (action.type) {
    case SESSION_READY:
      return { status: 'ready', user: action.user };
    case LOGGED_IN:
      return { status: 'ready', user: action.user };
    case LOGGED_OUT:
      return { status: 'ready', user: null };
    default:
      return state;
  }
}

export const sessionReady = (user) => ({ type: SESSION_READY, user });
export const loggedIn = (user) => ({ type: LOGGED_IN, user });
export const loggedOut = () => ({ type: LOGGED_OUT });

/** On page load, use the HttpOnly refresh cookie (if any) to get a fresh access token. */
export const restoreSession = () => async (dispatch) => {
  try {
    const session = await refreshSession();
    dispatch(sessionReady(session.user));
  } catch {
    setAccessToken(null);
    dispatch(sessionReady(null));
  }
};

export const login = (email, password) => async (dispatch) => {
  const session = await authApi.login(email, password);
  setAccessToken(session.accessToken);
  dispatch(loggedIn(session.user));
  return session.user;
};

export const logout = () => async (dispatch) => {
  try {
    await authApi.logout();
  } finally {
    setAccessToken(null);
    dispatch(loggedOut());
  }
};

export const selectUser = (state) => state.auth.user;
export const selectAuthReady = (state) => state.auth.status === 'ready';
