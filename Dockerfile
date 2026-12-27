FROM node:24-bookworm-slim AS web
WORKDIR /work/frontend
ENV NG_CLI_ANALYTICS=false
COPY frontend/package*.json ./
RUN npm ci --no-fund --no-audit
COPY frontend/ ./
RUN npm test -- --watch=false && npm run build

FROM maven:3.9-eclipse-temurin-21 AS server
WORKDIR /work/backend
COPY backend/pom.xml .
COPY backend/src ./src
COPY LICENSE /work/LICENSE
COPY --from=web /work/frontend/dist /work/frontend/dist
RUN mvn -B -ntp package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY --from=server /work/backend/target/quarkus-app/ ./
USER 1000:1000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "quarkus-run.jar"]
