#build stage, so maven isn't needed on the host
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
#dependencies get their own layer so code-only changes rebuild fast
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package

#runtime stage, just the jre and the jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/user-service.jar .
EXPOSE 8081
CMD ["java", "-jar", "user-service.jar"]
