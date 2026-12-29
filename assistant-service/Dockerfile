# Stage 1: build the jar. This stage is not part of the final image.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Copied alone first, so the dependencies are downloaded again only when pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# The tests run in GitHub Actions. They need a database, which does not exist here.
RUN mvn -B -q package -DskipTests && mv target/*.jar app.jar

# Stage 2: only the Java runtime and the jar.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/app.jar app.jar
# Never run as root.
USER app
EXPOSE 8081
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
