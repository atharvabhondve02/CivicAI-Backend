
# Stage 1: Build CivicAI
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN ./mvnw -B -DskipTests dependency:go-offline

COPY src ./src

RUN ./mvnw -B -DskipTests clean package

# Stage 2: Run CivicAI
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /workspace/target/civicai-backend-0.0.1-SNAPSHOT.jar app.jar

# Memory limits for Render free hosting
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m -XX:MaxMetaspaceSize=96m -XX:ReservedCodeCacheSize=32m -XX:MaxDirectMemorySize=32m -XX:+UseSerialGC"

EXPOSE 10000

ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT:-10000} --spring.profiles.active=prod"]
