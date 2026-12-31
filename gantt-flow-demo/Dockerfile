FROM maven:3.10-eclipse-temurin-21

# The Node.js binary that Vaadin downloads needs libatomic, which the base image lacks.
RUN apt-get update \
    && apt-get install -y --no-install-recommends libatomic1 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

# Build the demo and its add-on dependency from the multi-module project.
COPY pom.xml ./pom.xml
COPY gantt-flow-addon/pom.xml ./gantt-flow-addon/pom.xml
COPY gantt-flow-addon/src ./gantt-flow-addon/src
COPY gantt-flow-demo/pom.xml ./gantt-flow-demo/pom.xml
COPY gantt-flow-demo/.npmrc ./gantt-flow-demo/.npmrc
COPY gantt-flow-demo/src ./gantt-flow-demo/src
# Only the pom: the root pom lists the module, it isn't built.
COPY gantt-flow-it/pom.xml ./gantt-flow-it/pom.xml

RUN mvn -B -pl gantt-flow-demo -am install -DskipTests
# Resolve the Jetty Maven plugin and its dependencies during the image build.
RUN mvn -B -f gantt-flow-demo/pom.xml jetty:help

EXPOSE 10000

CMD ["sh", "-c", "exec mvn -o -B -f gantt-flow-demo/pom.xml jetty:run-war -Djetty.http.host=0.0.0.0 -Djetty.http.port=${PORT:-10000}"]
