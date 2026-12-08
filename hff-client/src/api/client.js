import axios from 'axios';

/**
 * One axios instance for the whole app.
 *  - The access token lives only in memory (never in localStorage or a readable cookie).
 *  - The refresh token is an HttpOnly cookie set by the auth service; the browser sends it automatically.
 *  - On a 401, the request is retried once after a silent refresh. Concurrent 401s share one refresh call.
 */
const api = axios.create({
  baseURL: process.env.REACT_APP_API_BASE || '/api/v1',
  withCredentials: true,
  timeout: 20000,
});

let accessToken = null;
let refreshPromise = null;
let onSessionChange = () => {};

export const setAccessToken = (token) => {
  accessToken = token;
};

export const setSessionChangeHandler = (handler) => {
  onSessionChange = handler;
};

/** Calls /auth/refresh once even if several requests need it at the same time. */
export const refreshSession = () => {
  if (!refreshPromise) {
    refreshPromise = axios
      .post(`${api.defaults.baseURL}/auth/refresh`, null, { withCredentials: true })
      .then((res) => {
        setAccessToken(res.data.accessToken);
        return res.data;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
};

api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config;
    const status = error.response?.status;
    const isAuthCall = original?.url?.startsWith('/auth/');
    if (status === 401 && original && !original._retried && !isAuthCall) {
      original._retried = true;
      try {
        const session = await refreshSession();
        onSessionChange(session); // lets the store pick up the refreshed user
        original.headers.Authorization = `Bearer ${session.accessToken}`;
        return api(original);
      } catch (refreshError) {
        setAccessToken(null);
        onSessionChange(null);
      }
    }
    return Promise.reject(error);
  },
);

/** Turns any API error into a message a person can read. */
export const errorMessage = (error, fallback = 'Something went wrong. Please try again.') => {
  const data = error?.response?.data;
  if (data?.errors) {
    return Object.entries(data.errors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join(' · ');
  }
  if (data?.message) return data.message;
  if (error?.code === 'ECONNABORTED') return 'The server took too long to respond.';
  if (!error?.response) return 'Cannot reach the server. Check your connection.';
  return fallback;
};

/** Field errors keyed by field name, for antd Form.setFields. */
export const fieldErrors = (error) => error?.response?.data?.errors || {};

/** multipart/form-data with a JSON "data" part and an optional "image" file. */
export const multipart = (data, image) => {
  const form = new FormData();
  form.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }));
  if (image) form.append('image', image);
  return form;
};

export default api;
