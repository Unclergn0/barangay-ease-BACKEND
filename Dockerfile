# Stage 1: Build application using Maven + Java 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Configure Google Asia-Pacific Maven Central mirror
RUN mkdir -p /root/.m2 && printf '%s\n' \
    '<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">' \
    '  <mirrors>' \
    '    <mirror>' \
    '      <id>google-maven-central-asia</id>' \
    '      <name>Google Asia Maven Central Mirror</name>' \
    '      <url>https://maven-central-asia.storage-download.googleapis.com/maven2/</url>' \
    '      <mirrorOf>central</mirrorOf>' \
    '    </mirror>' \
    '  </mirrors>' \
    '</settings>' \
    > /root/.m2/settings.xml

# Copy pom first for dependency caching
COPY pom.xml ./

# Download project dependencies
RUN mvn -B dependency:go-offline

# Copy source files
COPY src ./src

# Compile, run tests, and package
RUN mvn -B clean package

# Stage 2: Lightweight runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /app/target/barangay-ease-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]