# Etapa 1: compilacion con Maven y JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /workspace

RUN mkdir -p /root/.m2 && printf '<settings><mirrors><mirror><id>google-maven-central</id><name>Google Maven Central Mirror</name><url>https://maven-central.storage-download.googleapis.com/maven2/</url><mirrorOf>central</mirrorOf></mirror></mirrors></settings>\n' > /root/.m2/settings.xml

COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp clean package -DskipTests

# Etapa 2: ejecucion liviana con JRE 21 sin usuario root
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system yarinal \
    && useradd --system --gid yarinal --home-dir /app yarinal

COPY --from=builder /workspace/target/yarinal-crm-backend-*.jar /app/app.jar
RUN chown -R yarinal:yarinal /app

USER yarinal
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Duser.timezone=UTC", "-jar", "/app/app.jar"]
