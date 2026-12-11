FROM gradle:9.5.1-jdk21-alpine AS build
WORKDIR /src
COPY . .
# Dùng image Gradle cài sẵn thay vì gọi gradlew — gradlew tự tải gradle-9.5.1-bin.zip
# trực tiếp từ services.gradle.org (không qua registry Docker), rất chậm/hay timeout ở
# môi trường build này (phát hiện dogfood); pull image qua registry Docker luôn nhanh.
# Cache mount vẫn giữ dependency cache giữa các lần build cho nhanh.
RUN --mount=type=cache,target=/home/gradle/.gradle gradle bootJar --no-daemon

FROM eclipse-temurin:21-jre-alpine
COPY --from=build /src/build/libs/*.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app.jar"]
