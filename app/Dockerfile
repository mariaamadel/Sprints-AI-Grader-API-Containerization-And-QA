# syntax=docker/dockerfile:1
# Multi-stage build. Stage 1 has the JDK and Maven; the runtime stage has neither, so the
# build toolchain never ships in the final image.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src

# Dependency layer first so a code-only change does not re-download the world.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine AS runtime

# Non-root runtime user (client constraint from the discovery call).
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app

COPY --from=build /src/target/sprints-ai-grader.jar /app/app.jar

# Production profile, port 8080 only, non-root.
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
USER spring:spring

# Docker daemon reports readiness from this probe.
HEALTHCHECK --interval=30s --timeout=3s --start-period=15s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
