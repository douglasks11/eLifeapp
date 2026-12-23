# elifee API: Quarkus / Java 21. O servidor não precisa de Java nem Gradle.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY gradle gradle
COPY gradlew build.gradle.kts settings.gradle.kts gradle.properties ./
COPY src src
# Os testes precisam de Docker (Postgres e LocalStack descartáveis): rode ./gradlew test antes do deploy.
RUN --mount=type=cache,target=/root/.gradle sh ./gradlew --no-daemon --console=plain quarkusBuild

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /src/build/quarkus-app/ ./
USER app
EXPOSE 8085
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=4 \
  CMD wget -qO /dev/null http://127.0.0.1:8085/q/health/ready || exit 1
ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
