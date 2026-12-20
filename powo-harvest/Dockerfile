FROM tomcat:10.1-jdk17-temurin

COPY docker/bin/ bin/
COPY docker/conf/ conf/

RUN rm -rf webapps/* \
  && mkdir work/powop

ADD target/powo-harvest.war webapps/harvester.war
