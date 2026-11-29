FROM node:20-alpine AS builder

WORKDIR /app

COPY package*.json ./
RUN npm ci

# Commit SHA from CI becomes the Sentry release (build-time for source maps, runtime for the server SDK).
ARG GIT_SHA=
ENV SENTRY_RELEASE=$GIT_SHA
COPY . .
# SENTRY_AUTH_TOKEN is an optional BuildKit secret (--secret id=sentry_auth_token); source maps are uploaded only when present.
RUN --mount=type=secret,id=sentry_auth_token \
    SENTRY_AUTH_TOKEN="$(cat /run/secrets/sentry_auth_token 2>/dev/null || true)" npm run build

FROM node:20-alpine

WORKDIR /app

ARG GIT_SHA=
ENV SENTRY_RELEASE=$GIT_SHA

COPY --from=builder /app/build build/
COPY --from=builder /app/node_modules node_modules/
COPY --from=builder /app/package.json .

ENV PORT=3001
ENV HOST=0.0.0.0

EXPOSE 3001

CMD ["node", "build"]
