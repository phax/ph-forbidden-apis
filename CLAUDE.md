# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A jar that only ships [Forbidden APIs](https://github.com/policeman-tools/forbidden-apis) signature files for the
phax projects. There is no production Java code: the deliverable is `src/main/resources/forbidden-apis-java9.txt`, which consumers
reference by path from `signaturesArtifact`.

## Signature files

- All consumers are on Java 17 or later; the Java 8 file was removed in 1.1.2. Despite its name,
  `forbidden-apis-java9.txt` is the file for Java 17+.
- The file name is public API (consumers reference it by path) - never rename it.
- Performance rules are justified by measurements in `BENCHMARKS.md`. Adding or removing one needs a JMH
  measurement on Java 17, recorded there.
- The benchmark lives in `benchmark/`, a standalone Maven project: no parent POM (its forbidden-apis check would
  reject the measured JDK classes) and not a module of the root POM, so it is never published. Build and run with
  `j17 && mvn -f benchmark/pom.xml clean package && java -jar benchmark/target/benchmarks.jar`.
- Syntax: `@defaultMessage <text>` applies to the signatures that follow it; `#` starts a comment; method signatures
  use `class#method(paramtypes)` and `class#<init>(...)` for constructors.

## Build and test

- Java 17 (inherited from `com.helger:parent-pom`): `j17 && mvn clean install`.
- The only test, `ReadAllFuncTest`, parses every `*.txt` in `src/main/resources` with the forbidden-apis `Checker`
  and fails on signatures that cannot be resolved against the running JDK.

## Release notes

- No wiki: "News and Noteworthy" is in `README.md`. Also update the `<version>` in the README's Maven usage example
  on release.
