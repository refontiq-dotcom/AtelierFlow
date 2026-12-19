FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S atelierflow && adduser -S atelierflow -G atelierflow
COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p /app/uploads && chown -R atelierflow:atelierflow /app
USER atelierflow
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
