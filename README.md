# UdaSecurity

A Java-based home security application that tracks sensor status, monitors camera input,
and manages alarm states. Built as a multi-module Maven project with full unit test coverage
and static analysis reporting.

---

## Project Structure

```
catpoint-solution/
├── pom.xml                        ← Parent POM (shared dependencies, plugin management)
├── image-service/                 ← Standalone image analysis module
│   ├── pom.xml
│   └── src/main/java/
│       ├── module-info.java
│       └── com/udacity/catpoint/image/
│           ├── ImageService.java          ← Interface for image analysis
│           ├── FakeImageService.java      ← Random cat detection (for testing/demo)
│           └── AwsImageService.java       ← AWS Rekognition-backed implementation
└── security-service/              ← Main application module
    ├── pom.xml
    └── src/
        ├── main/java/
        │   ├── module-info.java
        │   └── com/udacity/catpoint/security/
        │       ├── application/           ← GUI panels and entry point
        │       │   ├── CatpointApp.java
        │       │   ├── CatpointGui.java
        │       │   ├── ControlPanel.java
        │       │   ├── DisplayPanel.java
        │       │   ├── ImagePanel.java
        │       │   ├── SensorPanel.java
        │       │   ├── StatusListener.java
        │       │   └── StyleService.java
        │       ├── data/                  ← Domain model and repository
        │       │   ├── AlarmStatus.java
        │       │   ├── ArmingStatus.java
        │       │   ├── Sensor.java
        │       │   ├── SensorType.java
        │       │   ├── SecurityRepository.java
        │       │   └── PretendDatabaseSecurityRepositoryImpl.java
        │       └── service/
        │           └── SecurityService.java  ← Core business logic
        └── test/java/
            └── com/udacity/catpoint/security/service/
                └── SecurityServiceTest.java  ← 25 unit tests
```

---

## Prerequisites

- Java 17 or higher
- Maven 3.8+

---

## Build Commands

Run all commands from the `catpoint-solution/` root directory.

### Clean previous builds
```bash
mvn clean
```

### Build and install both modules
```bash
mvn install
```

### Run unit tests only
```bash
mvn test -pl security-service
```

### Package into executable JAR
```bash
mvn package -pl security-service
```

### Run the application
```bash
java -jar security-service/target/security-service-1.0-SNAPSHOT-jar-with-dependencies.jar
```

### Generate SpotBugs static analysis report
```bash
mvn install site -pl security-service
```
Report is generated at:
```
security-service/target/site/spotbugs.html
```

---

## Application Requirements

The SecurityService implements and is tested against all 11 requirements:

| # | Requirement |
|---|-------------|
| 1 | If alarm is armed and a sensor becomes activated → PENDING_ALARM |
| 2 | If alarm is armed, sensor activated, and already PENDING → ALARM |
| 3 | If PENDING and all sensors are inactive → NO_ALARM |
| 4 | If alarm is active, sensor state changes do NOT affect alarm state |
| 5 | If sensor activated while already active and system is PENDING → ALARM |
| 6 | If sensor deactivated while already inactive → no alarm change |
| 7 | If camera detects a cat while ARMED_HOME → ALARM |
| 8 | If camera detects no cat → NO_ALARM (only if no sensors are active) |
| 9 | If system is disarmed → NO_ALARM |
| 10 | If system is armed → all sensors reset to inactive |
| 11 | If system is ARMED_HOME and camera shows a cat → ALARM |

---


## Unit Tests

**File:** `security-service/src/test/java/com/udacity/catpoint/security/service/SecurityServiceTest.java`

- **25 tests** covering all 11 requirements
- Uses `@Mock` for both `SecurityRepository` and `ImageService`
- Uses `@ParameterizedTest` with `@EnumSource` for branching conditions
- Uses `@BeforeEach` to initialize `SecurityService` before each test
- Test naming convention: `whatIsTested_condition_expectedResult`

---

## Module Descriptors

### image-service (`module-info.java`)
```java
module com.udacity.catpoint.image {
    exports com.udacity.catpoint.image;
    requires software.amazon.awssdk.services.rekognition;
    requires software.amazon.awssdk.auth;
    requires software.amazon.awssdk.regions;
    requires software.amazon.awssdk.core;
    requires software.amazon.awssdk.awscore;
    requires org.slf4j;
    requires java.desktop;
}
```

### security-service (`module-info.java`)
```java
module com.udacity.catpoint.security {
    requires com.udacity.catpoint.image;
    requires com.google.common;
    requires com.google.gson;
    requires org.slf4j;
    requires java.desktop;
    requires java.prefs;
    opens com.udacity.catpoint.security.data to com.google.gson;
    exports com.udacity.catpoint.security.application;
    exports com.udacity.catpoint.security.data;
    exports com.udacity.catpoint.security.service;
}
```

> The `data` package is opened to `com.google.gson` for reflection-based serialization
> used by `PretendDatabaseSecurityRepositoryImpl`.

---

## Optional: Enable AWS Image Recognition

To use real cat detection with AWS Rekognition:

1. Log into AWS Console → IAM → Users → Create User with programmatic access
2. Attach the `AmazonRekognitionFullAccess` policy
3. Copy your Access Key ID and Secret Access Key
4. Create the file `image-service/src/main/resources/config.properties`:

```properties
aws.id=YOUR_ACCESS_KEY_ID
aws.secret=YOUR_SECRET_ACCESS_KEY
aws.region=us-east-1
```

5. In `CatpointGui.java`, replace `FakeImageService` with `AwsImageService`:

```java
private final AwsImageService imageService = new AwsImageService();
```

---

## Dependencies

### Shared (Parent POM)
- JUnit 5 (`junit-jupiter`)
- Mockito (`mockito-core`, `mockito-junit-jupiter`)
- SLF4J (`slf4j-api`, `slf4j-simple`)

### image-service only
- AWS SDK Rekognition (`software.amazon.awssdk:rekognition`)

### security-service only
- Google Guava (`com.google.guava:guava`)
- Gson (`com.google.code.gson:gson`)
- MigLayout (`com.miglayout:miglayout-swing`)

---

## Features

- Multi-module Maven architecture
- Sensor-based alarm system
- Camera image analysis for cat detection
- AWS Rekognition integration (optional)
- Unit testing with JUnit 5 and Mockito
- Static analysis using SpotBugs
- Executable JAR packaging
