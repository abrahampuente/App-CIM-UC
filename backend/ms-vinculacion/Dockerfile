# Etapa 1: build con Maven (JDK 21)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# Etapa 2: runtime con JRE 21 y usuario sin privilegios
FROM eclipse-temurin:21-jre
RUN groupadd --system cimuce && useradd --system --gid cimuce --home-dir /app --shell /usr/sbin/nologin cimuce
WORKDIR /app
COPY --from=build --chown=cimuce:cimuce /build/target/ms-vinculacion-1.0.0.jar app.jar
USER cimuce
EXPOSE 8082
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=6 \
  CMD curl -fs http://localhost:8082/actuator/health | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
