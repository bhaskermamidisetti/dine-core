# Backend Dockerfile (multi-stage)

# 1) Build frontend with Node
FROM node:18-alpine AS node-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci --silent
COPY frontend/ .
RUN npm run build

# 2) Build backend with Gradle and include frontend dist into Spring resources
FROM gradle:8.6-jdk17 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle . .
# Copy built frontend static files into apis resources so Spring Boot serves them
COPY --from=node-build /app/frontend/dist ./apis/src/main/resources/static
# Build the apis module jar
RUN gradle clean :apis:bootJar --no-daemon

# 3) Runtime image
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /home/gradle/project/apis/build/libs/*.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
