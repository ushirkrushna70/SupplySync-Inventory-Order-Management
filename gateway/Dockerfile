FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -q -B package -DskipTests
FROM eclipse-temurin:17-jre
COPY --from=build /app/target/gateway.jar /app.jar
EXPOSE 8000
ENTRYPOINT ["java","-jar","/app.jar"]
