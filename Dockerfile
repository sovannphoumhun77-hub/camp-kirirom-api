# Multi-stage Dockerfile for Hotel Management System (Spring Boot 4 + Java 27)
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /app/target/*.war app.war
EXPOSE 8080
ENV PORT=8080
ENTRYPOINT ["java", "-Xmx360m", "-XX:+UseSerialGC", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.war"]
