FROM eclipse-temurin:17-jre

RUN mkdir -p /data/powop/cache

ADD target/powo-harvest.jar /app/app.jar

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-Xmx1g", "-XX:+HeapDumpOnOutOfMemoryError", "-jar", "/app/app.jar"]
