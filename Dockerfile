# syntax=docker/dockerfile:1

# ---------- Build stage ----------
# Copies the Maven project and runs "mvn package" (tests included).
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
COPY environment.properties ./
# The H2 file database URL in environment.properties is "./data/h2db";
# the directory must exist before the tests (or the application) start.
RUN mkdir -p /app/data
RUN mvn -B -q package

# ---------- Runtime stage ----------
# Minimal JRE image with the shaded jar and the environment configuration.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/Autosport-0.1.0.jar /app/Autosport-0.1.0.jar
COPY environment.properties /app/environment.properties
# The H2 file database is stored in ./data relative to the working directory.
RUN mkdir -p /app/data
ENTRYPOINT ["java", "-jar", "/app/Autosport-0.1.0.jar"]
CMD ["help"]
