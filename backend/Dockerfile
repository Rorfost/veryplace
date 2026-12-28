FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# Tests need Docker to start PostgreSQL, so they run in CI instead of here.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests && cp target/backend-*.jar app.jar
# Java starts faster when it does not have to look for the libraries inside our own file.
RUN java -Djarmode=tools -jar app.jar extract --destination unpacked

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
# At Render, only the group 1000 can read secret files, such as the certificate of the database.
RUN addgroup -g 1000 secrets && addgroup app secrets
# The libraries change less often than our code, so a new version has less to download.
COPY --from=build /app/unpacked/lib lib
COPY --from=build /app/unpacked/app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
