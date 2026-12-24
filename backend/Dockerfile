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

# Tuned for a 512 MB container. Spring needs about 200 MB outside the heap (classes, compiled code,
# threads), so the heap gets 35% of the container's limit; at 50% and above, simultaneous PDF exports
# got the process killed. glibc's per-thread memory pools are capped because they add to that too.
ENV MALLOC_ARENA_MAX=2
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=35", "-jar", "app.jar"]
