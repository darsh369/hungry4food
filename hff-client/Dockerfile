# ---------- build ----------
FROM node:18-alpine AS build
WORKDIR /app
# The Cypress binary is only needed for e2e tests, not for the production build.
ENV CYPRESS_INSTALL_BINARY=0
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY public ./public
COPY src ./src
COPY tailwind.config.js postcss.config.js jsconfig.json ./
RUN npm run build

# ---------- serve ----------
FROM nginx:1.25-alpine
# The gateway address differs between docker-compose and Kubernetes, so it is an env var.
ENV API_UPSTREAM=http://api-gateway:8081
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/build /usr/share/nginx/html
EXPOSE 80
