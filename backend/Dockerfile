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
EXPOSE 8080

# Run application
ENTRYPOINT ["java", "-jar", "target/contratos-poc-1.0.0-SNAPSHOT.jar"]