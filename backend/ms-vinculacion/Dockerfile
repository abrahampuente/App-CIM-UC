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
# Huella de memoria acotada (Fase 7, D7.x): el heap es el 60 % del límite del contenedor (mem_limit en
# docker-compose), Serial GC (menos memoria y hilos que G1 para un heap chico) y salida inmediata ante OOM.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+UseSerialGC", "-Xss512k", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
