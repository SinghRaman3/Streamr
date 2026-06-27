#Stage 1
FROM ubuntu:24.04 AS builder
RUN apt-get update && apt-get install -y openjdk-21-jdk maven
WORKDIR /app

COPY pom.xml .

RUN mvn dependency:go-offline

COPY src ./src

RUN mvn clean package -DskipTests

#Stage 2

FROM ubuntu:24.04
# Install ONLY what is needed to run the app (JRE and FFmpeg)
RUN apt-get update && apt-get install -y openjdk-21-jre ffmpeg
WORKDIR /app

COPY --from=builder /app/target/liveserver-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080 1935
ENTRYPOINT ["java", "-jar", "app.jar"]