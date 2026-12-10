FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY src src
RUN ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S medicare && adduser -S medicare -G medicare \
    && mkdir -p /var/lib/medicare/storage \
    && chown -R medicare:medicare /var/lib/medicare /app
COPY --from=build /workspace/target/*.jar app.jar
USER medicare
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
