FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# Copy only the parent pom and logs-api pom
COPY pom.xml pom.xml
COPY log-reporter/pom.xml log-reporter/pom.xml

# Install parent pom only, without building modules
RUN mvn -N -f pom.xml install -q

# Resolve logs-api dependencies
RUN mvn -f log-reporter/pom.xml dependency:go-offline -q

# Copy log-reporter sources
COPY log-reporter/src log-reporter/src

# Build log-reporter only
RUN mvn -f log-reporter/pom.xml clean package -DskipTests -q

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /build/log-reporter/target/log-reporter-1.0.0.jar app.jar
ENV APP_NAME=fdgdfgfg
ENTRYPOINT ["java", "-jar", "app.jar"]