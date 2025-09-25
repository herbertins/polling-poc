FROM openjdk:21-jdk-slim

# Install curl and maven for build
RUN apt-get update && apt-get install -y curl maven && rm -rf /var/lib/apt/lists/*

# Set working directory
WORKDIR /app

# Copy Maven files
COPY pom.xml .

# Download dependencies (cache layer)
RUN mvn dependency:go-offline -B

# Copy source code
COPY src src

# Build application
RUN mvn clean package -DskipTests

# Expose port
EXPOSE 8090

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8090/api/v1/saldos/health || exit 1

# Run application
ENTRYPOINT ["java", "-jar", "target/saldos-service-1.0.0-SNAPSHOT.jar"]