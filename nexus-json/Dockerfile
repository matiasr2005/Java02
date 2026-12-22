FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/nexus-json-1.0-SNAPSHOT.jar ./app.jar
COPY nexus.html salida.html styles.css app.js configuracion.json ./
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
RUN ln -sfn /app /frontend
