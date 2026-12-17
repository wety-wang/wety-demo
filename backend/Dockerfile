# 多阶段构建后端可执行镜像（Java 21 + Spring Boot 3.5）
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 先复制 pom.xml 缓存依赖，减少源码改动后的重复下载
COPY pom.xml ./
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine

ARG ARTIFACT_ID=backend
ARG APP_VERSION=1.0.0
ARG SERVER_PORT=6676

RUN apk add --no-cache curl tzdata \
    && addgroup -S app \
    && adduser -S -G app app \
    && mkdir -p /app/logs /app/static/upload \
    && chown -R app:app /app

WORKDIR /app

COPY --from=builder --chown=app:app /build/target/${ARTIFACT_ID}-${APP_VERSION}.jar /app/app.jar

USER app

VOLUME ["/app/logs", "/app/static/upload"]

EXPOSE ${SERVER_PORT}

ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms256m -Xmx512m"

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl -fsS http://127.0.0.1:6676/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
