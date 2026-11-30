# frontend: Vue 3 + Vite — multi-stage
# 1) build de produção com Node 22 (o package.json exige Node >= 22.18)
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# 2) Nginx serve os arquivos estáticos e repassa /api/ para o gateway
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
# O template é processado pelo entrypoint do Nginx (envsubst de ${API_UPSTREAM})
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
ENV API_UPSTREAM=gateway:8080
EXPOSE 80
