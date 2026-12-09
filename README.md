Logback more appenders
==================================================
Is additional appenders for [Logback](http://logback.qos.ch/) and provide better performance and data consistency without any concern.

## About this fork

This is a maintained fork of [sndyuk/logback-more-appenders](https://github.com/sndyuk/logback-more-appenders),
published as `io.github.montss:logback-more-appenders`.

- **1.8.9** is identical to upstream `com.sndyuk:logback-more-appenders:1.8.9`. Only the groupId differs.
- Java packages and appender class names are unchanged. To switch, replace the groupId `com.sndyuk` with
  `io.github.montss`. Existing `logback.xml` / `logback-spring.xml` files keep working.
- **2.0.0** removed the appenders deprecated in 1.x: the AWS SDK v1 appenders (`CloudWatchLogbackAppender`,
  `KinesisStreamLogbackAppender`) and the fluent-logger appender (`DataFluentAppender`). Before upgrading, switch to
  `CloudWatchLogbackAppenderV2`, `KinesisStreamLogbackAppenderV2` and `FluencyLogbackAppender`. Nothing else changed:
  2.x still runs on Java 8 and Logback 1.2.
- **3.0.0** moves to Java 17, Logback 1.4 and SLF4J 2, for Spring Boot 3.0, 3.1 and 3.2. Configuration files and
  appender options are unchanged. Stay on 2.x for Java 8 or Spring Boot 2.7.
- Planned changes are in the [roadmap](ROADMAP.md).

Bug reports, feature requests and pull requests are welcome through
[GitHub Issues](https://github.com/montss/logback-more-appenders/issues).

## Appenders

- [CloudWatch](https://aws.amazon.com/cloudwatch/)
    - `CloudWatchLogbackAppenderV2`, depends on [cloudwatchlogs](https://aws.amazon.com/sdk-for-java/) (AWS SDK for Java 2.x).

- [Kinesis Stream](https://aws.amazon.com/kinesis/data-streams/)
    - `KinesisStreamLogbackAppenderV2`, depends on [kinesis](https://aws.amazon.com/sdk-for-java/) (AWS SDK for Java 2.x).

- [fluency](https://github.com/komamitsu/fluency)
    - `FluencyLogbackAppender`, depends on [fluency](https://github.com/komamitsu/fluency).
    - Install fluentd before running logger.
    - Optional: send the SLF4J message template (`"User {} logged in"`) in its own field next to the formatted
      message, so log backends can group and count by template. The field is only added when the template differs
      from the message. Off by default:
      ```xml
      <captureMessageTemplate>true</captureMessageTemplate>
      <!-- Optional, default "message_template" -->
      <messageTemplateFieldName>message_template</messageTemplateFieldName>
      ```

## Spring Boot compatibility

| logback-more-appenders | Spring Boot | Java | Example |
|---|---|---|---|
| 3.x | 3.0, 3.1 and 3.2 | 17 and later | [spring-boot-3.x/logback-spring.xml](examples/spring-boot-3.x/logback-spring.xml) |
| 1.x, 2.x | 2.7 | 8, 17 | [spring-boot-2.7/logback-spring.xml](https://github.com/montss/logback-more-appenders/blob/v2.0.0/examples/spring-boot-2.7/logback-spring.xml) (at v2.0.0) |
| 1.x, 2.x | 3.0 and 3.1 | 17 | [spring-boot-3.x/logback-spring.xml](examples/spring-boot-3.x/logback-spring.xml) |

3.x is built against Logback 1.4, the version Spring Boot 3.0 to 3.2 use. Spring Boot 3.3 and later use Logback 1.5,
which 3.x is not checked against yet.

Logback and SLF4J versions come from Spring Boot's dependency management, not from this library.
Every 3.x row is checked in CI on each change (the 1.x and 2.x rows were checked when they were released): a
minimal Spring Boot app runs with the example config and must deliver its logs to Fluentd through
`FluencyLogbackAppender` without any Logback warning or error.

Jackson, which Fluency uses, should come from Spring Boot too. fluency asks for a newer Jackson than Spring Boot 3.0
manages, and CI checks that it runs on Spring Boot's version. Maven does this by default. In Gradle, use the
`io.spring.dependency-management` plugin (or `enforcedPlatform(...)`): a plain `platform(...)` lets Gradle pick the
highest requested Jackson, which then differs from the rest of your Spring Boot app.

```groovy
apply plugin: 'io.spring.dependency-management'

dependencyManagement {
    imports {
        mavenBom org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES
    }
}
```

Use the example that matches your Spring Boot version. Do not set `<name>` inside the appender. On Spring Boot 3
(Logback 1.4+) it renames the appender, `<appender-ref>` no longer finds it, and the root logger ends up without
appenders: nothing is logged, not even to the console, and no error is reported.

## Installing

### Maven
Configure your pom.xml:

    <dependencies>
    
      <dependency>
        <groupId>ch.qos.logback</groupId>
        <artifactId>logback-classic</artifactId>
        <version>${logback.version}</version>
      </dependency>
    
      <dependency>
        <groupId>io.github.montss</groupId>
        <artifactId>logback-more-appenders</artifactId>
        <version>2.0.0</version>
      </dependency>

      <!-- [Optional] If you use The CloudWatch V2 appender, You need to add the dependency(cloudwatchlogs). -->
      <dependency>
        <groupId>software.amazon.awssdk</groupId>
        <artifactId>cloudwatchlogs</artifactId>
        <version>${aws-v2.version}</version>
      </dependency>

      <!-- [Optional] If you use The Kinesis V2 appender, You need to add the dependency(kinesis). -->
      <dependency>
        <groupId>software.amazon.awssdk</groupId>
        <artifactId>kinesis</artifactId>
        <version>${aws-v2.version}</version>
        <optional>true</optional>
      </dependency>
    
      <!-- [Optional] If you use The Fluency appender, You need to add the dependency(fluency). -->
      <dependency>
        <groupId>org.komamitsu</groupId>
        <artifactId>fluency-core</artifactId>
        <version>${fluency.version}</version>
        <optional>true</optional>
      </dependency>
      <dependency>
        <groupId>org.komamitsu</groupId>
        <artifactId>fluency-fluentd</artifactId>
        <version>${fluency.version}</version>
        <optional>true</optional>
      </dependency>
    
    </dependencies>

### Gradle
Configure your build.gradle:

```groovy
dependencies {
    implementation "ch.qos.logback:logback-classic:${logbackVersion}"
    implementation 'io.github.montss:logback-more-appenders:2.0.0'

    // [Optional] If you use the CloudWatch V2 appender, you need to add the dependency (cloudwatchlogs).
    implementation "software.amazon.awssdk:cloudwatchlogs:${awsV2Version}"

    // [Optional] If you use the Kinesis V2 appender, you need to add the dependency (kinesis).
    implementation "software.amazon.awssdk:kinesis:${awsV2Version}"

    // [Optional] If you use the Fluency appender, you need to add the dependency (fluency).
    implementation "org.komamitsu:fluency-core:${fluencyVersion}"
    implementation "org.komamitsu:fluency-fluentd:${fluencyVersion}"
}
```

On Spring Boot, see [Spring Boot compatibility](#spring-boot-compatibility) for keeping Jackson at Spring Boot's
version.

### Configure your logback.xml
You can find the sample configuration files here:

- [AWS services, SDK v2 - logback-appenders-aws-v2.xml](https://github.com/montss/logback-more-appenders/blob/main/src/test/resources/logback-appenders-aws-v2.xml)
- [Fluentd (Fluency) - logback-appenders-fluentd.xml](https://github.com/montss/logback-more-appenders/blob/main/src/test/resources/logback-appenders-fluentd.xml)
- [Stdout/err - logback-appenders-std.xml](https://github.com/montss/logback-more-appenders/blob/main/src/test/resources/logback-appenders-std.xml)

- [logback.xml](https://github.com/montss/logback-more-appenders/blob/main/src/test/resources/logback.xml)
- [Spring Boot 2.7 - logback-spring.xml](https://github.com/montss/logback-more-appenders/blob/v2.0.0/examples/spring-boot-2.7/logback-spring.xml) (2.x and earlier)
- [Spring Boot 3.x - logback-spring.xml](examples/spring-boot-3.x/logback-spring.xml)

### 


### License
[Apache License, Version 2.0](LICENSE)
