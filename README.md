# ph-forbidden-apis

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger/ph-forbidden-apis/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger/ph-forbidden-apis/)
[![javadoc](https://javadoc.io/badge2/com.helger/ph-forbidden-apis/javadoc.svg)](https://javadoc.io/doc/com.helger/ph-forbidden-apis)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

[Forbidden APIs](https://github.com/policeman-tools/forbidden-apis) signature for my projects.
They are mostly about style and performance and not so much about correctness.
The measurements behind the performance rules are in [BENCHMARKS.md](BENCHMARKS.md).

## Usage in Maven

Put a call to the forbidden-apis plugin and add this as a signatureArtifact:

```xml
  <build>
...
    <plugins>
...
      <plugin>
        <groupId>de.thetaphi</groupId>
        <artifactId>forbiddenapis</artifactId>
        <version>3.2</version>
        <configuration>
          <failOnUnsupportedJava>false</failOnUnsupportedJava>
          <bundledSignatures>
            <!-- Choose the right signatures based on 'maven.compiler.target' property: -->
            <bundledSignature>jdk-unsafe</bundledSignature>
            <bundledSignature>jdk-deprecated</bundledSignature>
            <bundledSignature>jdk-internal</bundledSignature>
            <bundledSignature>jdk-non-portable</bundledSignature>
            <bundledSignature>jdk-system-out</bundledSignature>
            <bundledSignature>jdk-reflection</bundledSignature>
          </bundledSignatures>
          <signaturesArtifacts>
            <!-- Finally add this artifact --> 
            <signaturesArtifact>
              <groupId>com.helger</groupId>
              <artifactId>ph-forbidden-apis</artifactId>
              <version>1.1.1</version>
              <type>jar</type>
              <path>forbidden-apis-java9.txt</path>
            </signaturesArtifact>
          </signaturesArtifacts>
          <excludes>
             <!-- Example on how to exclude classes -->
            <exclude>**/TestClassToExclude.class</exclude>
          </excludes>
        </configuration>
        <executions>
          <execution>
            <goals>
              <!-- Execute for main and test -->
              <goal>check</goal>
              <goal>testCheck</goal>
            </goals>
          </execution>
        </executions>
      </plugin>
...
    </plugins>
...
  </build>
```

Run the check explicitly (one of them):
```
mvn forbiddenapis:check
mvn forbiddenapis:testCheck
```


# News and Noteworthy

* v1.1.2 - 2026-12-19
  * Removed `forbidden-apis-java8.txt` - all consumers are on Java 17 or later and use `forbidden-apis-java9.txt`
  * The signature test now fails on signatures that cannot be resolved
  * Allowed `java.io.StringWriter` and `String.replace(CharSequence,CharSequence)` again - on Java 17 the ph-commons alternatives are not faster
  * Updated the messages to name the actual ph-commons replacements
* v1.1.1 - 2018-03-28
  * Fixed a typo in Java9 file, and added a test for reading
* v1.1.0 - 2018-03-28
  * Changed filenames to `forbidden-apis-java8.txt` and `forbidden-apis-java9.txt`  
* v1.0.0 - 2017-03-29
  * Initial version containing `forbidden-apis.txt`

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
