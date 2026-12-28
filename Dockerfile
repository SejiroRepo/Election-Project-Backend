
# ==========================================
# BUILD STAGE
# ==========================================
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven configuration
COPY pom.xml .

# Download dependencies first for better caching
RUN mvn dependency:go-offline

# Copy application source
COPY src ./src

# Build Spring Boot application
RUN mvn clean package -DskipTests

# ==========================================
# RUNTIME STAGE
# ==========================================
FROM eclipse-temurin:21-jre

WORKDIR /app

# The production container must receive FRONTEND_URL from its deployment environment.
ENV SPRING_PROFILES_ACTIVE=prod

# Copy generated JAR
COPY --from=build /app/target/*.jar app.jar

# Render default port
EXPOSE 10000

# Start Spring Boot application
ENTRYPOINT ["sh", "-c", "java -jar app.jar --server.port=${PORT:-10000}"]
