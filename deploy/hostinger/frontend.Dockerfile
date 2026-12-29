FROM node:22-alpine AS build
WORKDIR /workspace/Frontend
COPY Frontend/package*.json ./
RUN npm ci
COPY Frontend/ ./
COPY agricycle-logo.svg /workspace/agricycle-logo.svg
COPY Backend/src/main/resources/metais-produtos-icv-v1.json /workspace/Backend/src/main/resources/metais-produtos-icv-v1.json
COPY Backend/src/main/resources/catalogo-insumos-icv-v1.json /workspace/Backend/src/main/resources/catalogo-insumos-icv-v1.json
COPY Backend/src/main/resources/referencias-tecnicas.json /workspace/Backend/src/main/resources/referencias-tecnicas.json
ENV VITE_API_URL=""
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /workspace/Frontend/dist /srv
