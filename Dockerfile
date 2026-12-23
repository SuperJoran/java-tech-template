# syntax=docker/dockerfile:1

# ---------- 1. Frontend: types from the shared spec + Vite build ----------
FROM node:24-alpine AS frontend
WORKDIR /build
COPY api/ api/
COPY frontend/package.json frontend/package-lock.json frontend/
RUN --mount=type=cache,target=/root/.npm cd frontend && npm ci
COPY frontend/ frontend/
RUN cd frontend && npm run build

# ---------- 2. Backend: interfaces from the shared spec + Spring Boot jar ----------
# Tests need Docker (Testcontainers), so they run outside the image build.
FROM maven:3.9-eclipse-temurin-25 AS backend
WORKDIR /build
COPY api/ api/
COPY backend/pom.xml backend/
RUN --mount=type=cache,target=/root/.m2 cd backend && mvn -B -q dependency:go-offline || true
COPY backend/ backend/
COPY --from=frontend /build/frontend/dist/ backend/src/main/resources/static/
RUN --mount=type=cache,target=/root/.m2 cd backend \
    && mvn -B -q package -DskipTests \
    && cp target/tech-stack-*.jar /build/app.jar

# ---------- 3. Runtime ----------
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=backend /build/app.jar app.jar
USER app
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
