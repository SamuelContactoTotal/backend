# ================================================================================
# Multi-stage Dockerfile for Call Center Backend (Spring Boot)
# ================================================================================

# ================================================================================
# Stage 1: Build Stage
# ================================================================================
FROM maven:3.9-eclipse-temurin-17 AS build

LABEL maintainer="Call Center System"
LABEL description="Spring Boot Backend Build Stage"

# Set working directory
WORKDIR /app

# Copy Maven configuration file
COPY pom.xml .

# Download dependencies (cached layer if pom.xml doesn't change)
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build application (skip tests for faster build)
# To include tests, remove -DskipTests flag
RUN mvn clean package -DskipTests

# ================================================================================
# Stage 2: Runtime Stage
# ================================================================================
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="Call Center System"
LABEL description="Spring Boot Backend Runtime"

# Set working directory
WORKDIR /app

# Create non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring

# Create necessary directories
RUN mkdir -p /var/recordings /app/logs && \
    chown -R spring:spring /var/recordings /app/logs

# Copy JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Change ownership of application files
RUN chown -R spring:spring /app

# Switch to non-root user
USER spring

# Expose application port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# JVM options for production
ENV JAVA_OPTS="-Xmx1G -Xms512M -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+UseStringDeduplication"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

# ================================================================================
# Build Instructions:
# ================================================================================
#
# Build the image:
#   docker build -t callcenter-backend:latest .
#
# Run the container:
#   docker run -d -p 8080:8080 \
#     -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/callcenter_db \
#     -e SPRING_DATASOURCE_USERNAME=callcenter_user \
#     -e SPRING_DATASOURCE_PASSWORD=callcenter_pass \
#     --name callcenter-backend \
#     callcenter-backend:latest
#
# View logs:
#   docker logs -f callcenter-backend
#
# ================================================================================
