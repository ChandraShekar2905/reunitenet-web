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

# Unpack the fat jar into app.jar + lib/*.jar: class data sharing (below) can't read jars nested inside a jar.
RUN java -Djarmode=tools -jar target/*.jar extract --destination extracted --application-filename app.jar

# ---- Stage 2: run -----------------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Don't run as root inside the container.
RUN groupadd --system app && useradd --system --gid app app

COPY --from=build --chown=app:app /app/extracted/ ./
RUN chown app:app /app
USER app

# Class data sharing (CDS): start the app once now, save its loaded classes to app.jsa, and let every real start map
# that file instead of parsing thousands of classes again. The run stops before serving anything, and the settings
# after spring.context.exit keep it away from a database, which doesn't exist during a build. The secret is a dummy.
RUN REUNITENET_SECURITY_JWT_SECRET=build-time-dummy-never-used-to-sign \
    java -XX:ArchiveClassesAtExit=app.jsa -XX:MaxRAMPercentage=35 -Xlog:cds=off -Xlog:cds+dynamic=off \
    -Dspring.context.exit=onRefresh \
    -Dspring.flyway.enabled=false \
    -Dspring.jpa.hibernate.ddl-auto=none \
    -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    -jar app.jar \
    && test -s app.jsa

# Hosts like Render and Railway pass the port in $PORT; server.port reads it (default 8080).
EXPOSE 8080

# Tuned for a 512 MB container. Spring needs about 200 MB outside the heap (classes, compiled code,
# threads), so the heap gets 35% of the container's limit; at 50% and above, simultaneous PDF exports
# got the process killed. glibc's per-thread memory pools are capped because they add to that too.
#
# Tuned for a fraction of a CPU too: TieredStopAtLevel=1 keeps only the JVM's quick compiler (C1). The optimizing one
# (C2) competes with startup for the CPU. Together with CDS it makes a start at 0.1 CPU
# about five times faster (side by side: 36 s instead of 200 s).
# On a host with a full CPU or more, reconsider that flag: C2 makes long-running heavy work faster.
ENV MALLOC_ARENA_MAX=2
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-XX:TieredStopAtLevel=1", "-XX:MaxRAMPercentage=35", "-jar", "app.jar"]
