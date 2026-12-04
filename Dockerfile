
# Stage 1: Build the Java application
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

COPY backend/pom.xml .
RUN mvn -B dependency:go-offline

COPY backend/src ./src
RUN mvn -B -DskipTests package

# Stage 2: Run the packaged application
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /build/target/officeque.jar /app/officeque.jar

RUN mkdir -p /app/uploads && \
    chown -R 10001:10001 /app

USER 10001:10001

ENV OFFICEQUE_PROFILE=production
ENV OFFICEQUE_UPLOAD_DIR=/app/uploads

EXPOSE 8080

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-jar", "/app/officeque.jar"]
