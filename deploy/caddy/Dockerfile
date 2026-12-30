# syntax=docker/dockerfile:1

# Builds the website from the satmis-frontend repository (the "frontend" build context in docker-compose.yml)
FROM node:24-alpine AS build
WORKDIR /workspace
COPY --from=frontend package.json package-lock.json ./
RUN npm ci
COPY --from=frontend . .
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /workspace/dist /srv
