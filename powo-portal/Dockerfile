FROM eclipse-temurin:17-jre

ADD target/powo-portal.jar /app/app.jar

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-Xmx1800m", "-XX:+UseG1GC", "-jar", "/app/app.jar"]
