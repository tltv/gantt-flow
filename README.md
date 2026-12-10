# Gantt Flow addon

Project root of the Gantt component addon, Flow integration for Vaadin 25 platform.

Multi-module Maven project with two modules: gantt-flow-addon and gantt-flow-demo. 

- `gantt-flow-addon` contains add-on sources build into JAR deliverable.
- `gantt-flow-demo` contains demo application build into WAR package.

# Demo

https://gantt-flow.onrender.com/

# Example

```java
Gantt gantt = new Gantt();
Step step = new Step();
step.setCaption("First Step");
step.setBackgroundColor("#9cfb84");
step.setStartDate(LocalDate.now().atTime(12, 0));
step.setEndDate(step.getStartDate().plusWeeks(1));
gantt.addStep(step);

```

## Resolutions

The timeline supports `Hour`, `Day`, `Week`, `Month` and `Year` resolutions (`org.vaadin.tltv.gantt.model.Resolution`). Use `setStartDateTime`/`setEndDateTime` with `Hour` resolution and `setStartDate`/`setEndDate` with the others.

```java
gantt.setResolution(Resolution.Month);
gantt.setStartDate(LocalDate.of(2026, 1, 1));
gantt.setEndDate(LocalDate.of(2027, 12, 31));
```

# Dependencies

Main component class `org.vaadin.tltv.gantt.Gantt` is a Java wrapper for `tltv-gantt-element` web component. This requires two dependecies:
- `tltv-gantt-element` (https://github.com/tltv/gantt-element)
- `tltv-timeline-element` (https://github.com/tltv/timeline-element).

Timeline element and gantt element depends on following libraries:
- Lit (https://lit.dev/)

# Install

Add the dependency from Maven Central:

```xml
<dependency>
    <groupId>io.github.tltv</groupId>
    <artifactId>gantt-flow-addon</artifactId>
    <version>25.3.0</version>
</dependency>
```

Versions up to 25.1.0 are published as `org.vaadin.addons.tltv.gantt:gantt-flow-addon` in the Vaadin Directory Maven repository (https://maven.vaadin.com/vaadin-addons).

Latest version and instructions are available in Vaadin Directory: https://vaadin.com/directory/component/gantt-flow-add-on

## Development instructions

Building the component and demo in development mode:
1. Run `mvn clean install` (add `-DskipITs` to skip the browser tests)

Running the browser tests (Playwright, Chromium) in `gantt-flow-it`:
1. Run `mvn verify -pl gantt-flow-it -am` in the project root. Chromium is downloaded on the first run.
2. Screenshots of failed checks are saved in `gantt-flow-it/target/it-artifacts`.

Starting the gantt-flow-demo server in development mode:
1. `cd gantt-flow-demo`
2. Run `mvn jetty:run`
3. Open http://localhost:8080 in the browser.

Running the demo in Docker from the project root:
1. Build the image: `docker build -f gantt-flow-demo/Dockerfile -t gantt-flow-demo .`
2. Start the container: `docker run --rm -p 10000:10000 gantt-flow-demo`
3. Open http://localhost:10000 in the browser.

Building the component and demo in production mode and running it:
1. Run `mvn package`
2. `cd gantt-flow-demo`
3. Run `mvn jetty:run-war`

Releasing:
1. Set the release version in the poms and commit.
2. Push a matching tag, e.g. `git tag 25.3.0 && git push origin 25.3.0`. The Publish workflow builds, tests and publishes `io.github.tltv:gantt-flow-addon` to Maven Central, and Vaadin Directory picks up the new version from there.

## License
MIT - Tomi Virtanen
