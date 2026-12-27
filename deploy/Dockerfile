FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY quarkus-app/ ./
USER 1000:1000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "quarkus-run.jar"]
