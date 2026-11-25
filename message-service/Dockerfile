FROM maven:3.9.11-eclipse-temurin-21-alpine AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN MAVEN_OPTS="-Xms32m -Xmx192m -XX:+UseSerialGC -XX:ActiveProcessorCount=2" mvn -B -ntp package

FROM eclipse-temurin:21-jre-alpine-3.23
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build /build/target/service.jar /app/service.jar
USER app
ENV JAVA_TOOL_OPTIONS="-Xms24m -Xmx192m -XX:+UseSerialGC"
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
