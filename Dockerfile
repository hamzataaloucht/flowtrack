# Build and test FlowTrack in a container: the same Java 17 and Maven everywhere,
# so "it works on my machine" is checked on a clean machine.
#
#   docker build -t flowtrack-tests:1.0.0 .      the image is only built if every test passes
#   docker run --rm flowtrack-tests:1.0.0         runs the whole test suite again (BUILD SUCCESS at the end)
#
# The JavaFX window itself is not in a container: it needs the user's screen.

# 1. Java 17, the Maven wrapper and every dependency. Copied before the sources,
#    so this layer is only rebuilt when pom.xml changes.
FROM eclipse-temurin:17-jdk AS deps
# JavaFX for Linux, as in the Jenkinsfile: the tests never open a window (fixes the build on Apple Silicon)
ENV MAVEN_ARGS="-Djavafx.platform=linux"
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -ntp -q dependency:go-offline

# 2. The sources, then the full build: unit tests, acceptance tests, coverage gate (80 %).
FROM deps AS test
COPY src src
RUN ./mvnw -B -ntp verify
CMD ["./mvnw", "-B", "-ntp", "verify"]
