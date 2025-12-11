ARG SERVICE_NAME
ARG SERVICE_PORT

FROM maven:3.9.6-eclipse-temurin-17 AS build

ARG SERVICE_NAME
ARG SERVICE_PORT
ENV SERVICE_NAME=${SERVICE_NAME}
ENV SERVICE_PORT=${SERVICE_PORT}

WORKDIR /workspace
COPY . .

# Clear cache, compile first, then package with retries
RUN mvn dependency:purge-local-repository -DreResolve=false
RUN mvn clean compile -DskipTests
RUN mvn clean package -pl "${SERVICE_NAME}" -am -DskipTests

FROM openjdk:17.0.1-jdk-slim
WORKDIR /app
ARG SERVICE_NAME
COPY --from=build /workspace/${SERVICE_NAME}/target/*.jar app.jar
ARG SERVICE_PORT
EXPOSE ${SERVICE_PORT}
ENTRYPOINT ["java", "-jar", "app.jar"]