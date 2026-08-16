# Imagen base: JRE 17 (Alpine, ligera).
FROM eclipse-temurin:17-jre-alpine

# Etiquetas informativas.
LABEL maintainer="BNK service-builder"
LABEL description="Credit CRUD microservice for the BNK banking platform (Part I)"

WORKDIR /app

# Copia el jar generado por `mvn package` (spring-boot-maven-plugin).
COPY target/bnk-credit-service-*.jar /app/app.jar

# Credit Service escucha en 8083.
EXPOSE 8083

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
