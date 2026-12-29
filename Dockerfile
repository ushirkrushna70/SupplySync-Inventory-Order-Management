FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY backend/ .
RUN mvn -q -B package -DskipTests
FROM eclipse-temurin:17-jre
COPY --from=build /app/target/supplysync.jar /app.jar
EXPOSE 8081
ENTRYPOINT ["java","-jar","/app.jar"]
