# core-service: monólito modular (Spring Boot 4, Java 17)
# Multi-stage: compila dentro do Docker, então um clone limpo sobe só com
# `docker compose up --build` (não é preciso rodar o Maven antes).

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Baixa as dependências numa camada própria (cache entre builds)
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
