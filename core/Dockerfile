# syntax=docker/dockerfile:1
# Build context is the repository root:  docker build -f core/Dockerfile .
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY core/pom.xml core/pom.xml
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -q -pl core dependency:go-offline
COPY db db
COPY core/src core/src
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -q -pl core -DskipTests package

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && groupadd --system byt && useradd --system --gid byt --home-dir /app byt
WORKDIR /app
COPY --from=build /src/core/target/byt-core-*.jar /app/app.jar
USER byt
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
