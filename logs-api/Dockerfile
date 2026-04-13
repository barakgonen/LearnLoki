FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# Copy only the parent pom and logs-api pom
COPY pom.xml pom.xml
COPY logs-api/pom.xml logs-api/pom.xml

# Install parent pom only, without building modules
RUN mvn -N -f pom.xml install -q

# Resolve logs-api dependencies
RUN mvn -f logs-api/pom.xml dependency:go-offline -q

# Copy logs-api sources
COPY logs-api/src logs-api/src

# Build logs-api only
RUN mvn -f logs-api/pom.xml clean package -DskipTests -q

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /build/logs-api/target/logs-api-1.0.0.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]