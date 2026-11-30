
# Stage 1: Build the Spring Boot backend
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Copy the entire project
COPY . .

# Give Gradle permission to execute
RUN chmod +x gradlew

# Build the backend application
RUN ./gradlew :backend:bootJar -x test --no-daemon

# Locate and copy the executable JAR
RUN set -eux; \
    JAR="$(find backend/build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' | head -n 1)"; \
    test -n "$JAR"; \
    cp "$JAR" /app/app.jar

# Stage 2: Run the backend
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/app.jar app.jar

# Render provides the PORT environment variable
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
