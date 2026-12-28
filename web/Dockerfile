# elifee web: build do Vite servido por nginx.
# As VITE_* ficam gravadas no JavaScript: mudou domínio ou client id, faça o deploy de novo.
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-fund --no-audit
COPY . .
ARG VITE_API_URL
ARG VITE_CASDOOR_URL
ARG VITE_CASDOOR_CLIENT_ID
RUN : "${VITE_API_URL:?}" "${VITE_CASDOOR_URL:?}" "${VITE_CASDOOR_CLIENT_ID:?}" && npm run build \
  && sed -i "s|__ORIGENS__|$VITE_API_URL $VITE_CASDOOR_URL|g" nginx.conf

FROM nginxinc/nginx-unprivileged:1.29-alpine
COPY --from=build /app/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=4 \
  CMD wget -qO /dev/null http://127.0.0.1:8080/ || exit 1
