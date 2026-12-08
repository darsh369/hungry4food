# hff-client

React 18 + Ant Design + Tailwind + Redux. Talks only to the API gateway at `/api/v1`.

| Command | What it does |
|---|---|
| `npm start` | Dev server on :3000, proxies `/api` to the gateway on :8081 |
| `npm run test:ci` | Unit tests (Jest + Testing Library) |
| `npm run build` | Production build |
| `npm run cy:run` | End-to-end tests. Needs the full stack running (`docker compose up`) |

Auth model: the access token is kept in memory only; the refresh token is an HttpOnly cookie, so
page scripts can't read either from storage. On reload the app calls `/auth/refresh` to restore the session.
