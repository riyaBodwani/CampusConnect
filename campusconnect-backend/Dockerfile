# ==============================================================================
# CampusConnect Backend - Multi-Stage Production Dockerfile (Java 17)
# ==============================================================================

# Stage 1: Build executable Spring Boot fat JAR
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

# Download dependencies first for better Docker layer caching
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy application source and build artifact
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal JRE 17 runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Run as unprivileged user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /app/target/*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS:--XX:MaxRAMPercentage=75.0} -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
