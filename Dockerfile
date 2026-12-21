
# Etapa 1: Compilación con Java 21
FROM eclipse-temurin:21-jdk AS buildstage

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN apt-get update && apt-get install -y maven \
    && mvn clean package -DskipTests \
    && rm -rf /var/lib/apt/lists/*

# Etapa 2: Ejecución con Java 21
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=buildstage /app/target/ms-administracion-archivos-1.0.0.jar app.jar

RUN mkdir -p /app/efs

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
