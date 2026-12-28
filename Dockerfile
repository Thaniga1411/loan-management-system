# One image recipe for all four Spring Boot services: pass the module name as SERVICE.
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -q -pl ${SERVICE} package -DskipTests

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN useradd --system app
USER app
COPY --from=build /src/${SERVICE}/target/${SERVICE}.jar /app.jar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app.jar"]
