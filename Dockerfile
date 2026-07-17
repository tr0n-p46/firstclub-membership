# --- Build stage -----------------------------------------------------------
# Uses the Gradle image so no wrapper jar needs to be vendored in the repo.
FROM gradle:8.7-jdk21 AS build
WORKDIR /workspace
COPY build.gradle settings.gradle ./
COPY src src
RUN gradle bootJar --no-daemon -x test

# --- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN useradd --system --create-home appuser
COPY --from=build /workspace/build/libs/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
