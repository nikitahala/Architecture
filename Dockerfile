FROM maven:3.9-eclipse-temurin-21 AS tests
WORKDIR /work
COPY pom.xml mirror.xml .
COPY src src
RUN mvn -B -ntp -s mirror.xml clean package || mvn -B -ntp clean package
CMD ["sh","-c","mvn -o -B -ntp -s mirror.xml test || mvn -o -B -ntp test"]

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app
COPY --from=tests /work/target/focus.jar /app/focus.jar
ENTRYPOINT ["java","-Djava.awt.headless=true","-jar","/app/focus.jar"]
CMD ["--demo"]
