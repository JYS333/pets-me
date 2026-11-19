# 通用后端镜像：通过 MODULE 参数构建 ruoyi-admin 或 ruoyi-front
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY ruoyi-common/pom.xml ruoyi-common/
COPY ruoyi-api/pom.xml ruoyi-api/
COPY ruoyi-framework/pom.xml ruoyi-framework/
COPY ruoyi-system/pom.xml ruoyi-system/
COPY ruoyi-quartz/pom.xml ruoyi-quartz/
COPY ruoyi-generator/pom.xml ruoyi-generator/
COPY ruoyi-pets/pom.xml ruoyi-pets/
COPY ruoyi-front/pom.xml ruoyi-front/
COPY ruoyi-admin/pom.xml ruoyi-admin/
COPY ruoyi-ui/pom.xml ruoyi-ui/
RUN mvn -B -q -pl ruoyi-admin -am dependency:go-offline -DskipTests || true
COPY . .
ARG MODULE=ruoyi-front
RUN mvn -B -q -pl ${MODULE} -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
ARG MODULE=ruoyi-front
COPY --from=build /workspace/${MODULE}/target/*.jar app.jar
ENV TZ=Asia/Shanghai
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
