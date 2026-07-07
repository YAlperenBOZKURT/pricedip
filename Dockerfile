# build
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# cache dependencies separately from source changes
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline

COPY src/ src/
RUN ./mvnw -q -B package -DskipTests

# runtime
FROM eclipse-temurin:21-jre
# curl is needed by the healthcheck
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 1001 pricedip
WORKDIR /app
COPY --from=build /app/target/pricedip-*.jar app.jar
USER pricedip
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
