# ---- Stage 1: build the jar with the Maven wrapper that is already in the project ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -q -DskipTests package

# ---- Stage 2: small runtime image with only the Java runtime and the jar ----
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
# Settings can be changed without rebuilding, for example: -e SERVER_PORT=9090
ENTRYPOINT ["java", "-jar", "app.jar"]
