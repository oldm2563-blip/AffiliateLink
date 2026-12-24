# Stage 1: build the jar with Maven and JDK 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml lombok.config ./
COPY src ./src
# The cache mount keeps Maven dependencies between builds.
# Tests need Docker (Testcontainers), so they are not run here: run them before building.
RUN --mount=type=cache,target=/root/.m2 mvn -B package -Dmaven.test.skip=true

# Stage 2: the delivered image, JRE 17 only
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /src/target/*.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
