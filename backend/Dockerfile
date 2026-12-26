FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml maven-settings.xml ./
COPY src ./src
RUN mvn -s maven-settings.xml -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends --only-upgrade apt libapt-pkg7.0 \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /src/target/vetassist-api-1.0.0.jar app.jar
USER 10001:10001
HEALTHCHECK --interval=30s --timeout=10s --start-period=300s CMD curl -fsS --max-time 8 http://127.0.0.1:8080/api/health/ready >/dev/null || exit 1
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
