# Two-stage build: a full JDK + Maven stage compiles the jar, then only the jar
# is copied into a slim JRE image. The final image has no source, no Maven, no JDK.
#
# Build:  docker build -t reunitenet-backend backend
# Tests are not run here: CI runs ./mvnw verify (Testcontainers needs Docker,
# which isn't available inside a docker build).

# ---- Stage 1: build ---------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Copy only the build files first and download dependencies. Docker caches this
# layer, so later builds skip the download unless pom.xml changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q package -DskipTests

# ---- Stage 2: run -----------------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Don't run as root inside the container.
RUN groupadd --system app && useradd --system --gid app app

COPY --from=build /app/target/*.jar app.jar
USER app

# Hosts like Render and Railway pass the port in $PORT; server.port reads it (default 8080).
EXPOSE 8080

# Size the heap from the container's memory limit, not the host's.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
