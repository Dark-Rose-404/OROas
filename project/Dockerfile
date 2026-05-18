FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /com.app
COPY . .
RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /com.app

# 🌟 FIX: Point to the 'controller' module's target folder instead of the root target folder
# 🌟 ALSO: Match the artifactId "event-controller" that you defined in your child pom.xml
COPY --from=build /com.app/controller/target/event-controller-1.0-SNAPSHOT.jar com.app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "com.app.jar"]