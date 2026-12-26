FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG VITE_API_URL=/api
ENV VITE_API_URL=$VITE_API_URL
ARG VITE_DEMO_MODE=false
ENV VITE_DEMO_MODE=$VITE_DEMO_MODE
RUN npm run build
FROM nginx:1.27-alpine
ENV BACKEND_API_URL=http://backend:8080
ENV BACKEND_API_HOST=backend
ENV NGINX_ENVSUBST_FILTER=BACKEND_API_(URL|HOST)
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
HEALTHCHECK --interval=30s --timeout=5s --start-period=15s CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
EXPOSE 80
