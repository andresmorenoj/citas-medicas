# ---------- Etapa 1: compilar y generar el JAR con Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# ---------- Etapa 2: imagen liviana que solo ejecuta el JAR ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/citas-medicas.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
