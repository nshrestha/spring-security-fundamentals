FROM maven:3.9.11-amazoncorretto-25 AS build
WORKDIR /workspace
COPY pom.xml pom.xml
COPY banking-common banking-common
COPY api-gateway api-gateway
COPY auth-service auth-service
COPY user-service user-service
COPY account-service account-service
COPY transaction-service transaction-service
COPY notification-service notification-service
ARG SERVICE
RUN mvn -f pom.xml -pl ${SERVICE} -am package -DskipTests

FROM amazoncorretto:25-alpine
ARG SERVICE
COPY --from=build /workspace/${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
