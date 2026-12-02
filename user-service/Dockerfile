# Stage 1: compile and package with Maven (no Maven needed on your machine).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Download dependencies first, in their own layer, so code-only changes rebuild fast.
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package

# Stage 2: run with just a Java runtime; Maven and the source code are left behind.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/user-service.jar .
EXPOSE 8081
CMD ["java", "-jar", "user-service.jar"]
