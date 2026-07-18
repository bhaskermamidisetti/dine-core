# Backend Dockerfile (multi-stage) - builds the apis module
FROM gradle:8.6-jdk17 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle . .
# Build only the apis module to produce the bootJar
RUN gradle clean :apis:bootJar --no-daemon

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
# Copy the generated jar from the apis module
COPY --from=build /home/gradle/project/apis/build/libs/*.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
