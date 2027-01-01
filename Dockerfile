# Backend Dockerfile (multi-stage)

# 1) Build frontend with Node
FROM node:18-alpine AS node-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci --silent
COPY frontend/ .
RUN npm run build

# 2) Build backend with Gradle and include frontend dist into Spring resources
FROM gradle:8.12-jdk21 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle . .
# Copy built frontend static files into the config application resources
COPY --from=node-build /app/frontend/dist ./features/config/src/main/resources/static
# Build the executable config module jar
RUN gradle clean :features:config:bootJar --no-daemon

# 3) Runtime image
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /home/gradle/project/features/config/build/libs/app.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
