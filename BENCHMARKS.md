# Benchmarks behind the performance rules

Several signatures in `forbidden-apis-java9.txt` exist for performance reasons. This file records the
measurements on Java 17 that decided which of them were kept (for version 1.1.2).

## Setup

* JMH 1.37, Temurin 17.0.21 on macOS, ph-base 12.9.3
* Mode average time, 2 forks, 4 warmup and 5 measurement iterations of 1 second each
* Every I/O run reads or writes 16 KiB. The stream is passed to a method that is never inlined, like
  real code that passes a stream to a library, so that the JIT cannot remove the locks by escape analysis.
  The "local" row keeps the stream local to show the effect of lock elision.
* On Java 17 biased locking is off by default (JEP 374, `UseBiasedLocking=false`), so every uncontended
  `synchronized` call costs an atomic operation.
* Smaller is better; "Factor" is JDK time divided by ph-commons time.

## Running the benchmark

The source is in `benchmark/`, a standalone Maven project that is not part of the published artefact:

```
cd benchmark
mvn clean package
java -jar target/benchmarks.jar
```

A full run takes about 15 minutes. Pass a regular expression to run only some benchmarks, e.g.
`java -jar target/benchmarks.jar "baos|replace"`.

## I/O classes and `Properties`

The JDK classes are `synchronized`; the ph-commons `NonBlocking*` classes are the unsynchronised versions.

| JDK class | Access pattern | JDK (µs) | ph-commons (µs) | Factor | Verdict |
|---|---|---:|---:|---:|---|
| `ByteArrayInputStream` | `read()` per byte | 56.9 | 16.2 | 3.5 | keep |
| `ByteArrayOutputStream` | `write(int)` | 52.4 | 14.8 | 3.5 | keep |
| `ByteArrayOutputStream` | `write(int)`, local | 15.0 | 7.4 | 2.0 | keep |
| `ByteArrayOutputStream` | 64-byte chunks | 4.1 | 1.5 | 2.7 | keep |
| `BufferedInputStream` | `read()` per byte | 55.8 | 16.5 | 3.4 | keep |
| `BufferedInputStream` | 4 KiB chunks | 0.66 | 0.58 | 1.1 | keep |
| `BufferedOutputStream` | `write(int)` | 51.5 | 8.7 | 5.9 | keep |
| `BufferedReader` | `read()` per char | 52.7 | 29.5 | 1.8 | keep |
| `BufferedReader` | `readLine()` | 6.5 | 6.1 | 1.1 | keep |
| `BufferedWriter` | `write(int)` | 54.3 | 18.1 | 3.0 | keep |
| `StringReader` | `read()` per char | 52.3 | 11.6 | 4.5 | keep |
| `StringWriter` | `write(int)` | 58.5 | 58.9 | 1.0 | **removed** |
| `PushbackInputStream` | `read()`, `unread` every 8th byte | 52.1 | 18.9 | 2.8 | keep |
| `PushbackReader` | `read()` per char | 291.8 | 11.6 | 25 | keep |
| `Properties` | 100 × `getProperty` | 0.235 | 0.140 | 1.7 | keep |
| `Properties` | 100 × `setProperty` on a new instance | 2.36 | 0.80 | 2.9 | keep |

* The gain comes from calls per byte or per char. Bulk calls take one lock per call and are about equal.
* `NonBlockingStringWriter` appends to a `StringBuilder`, `StringWriter` to a `StringBuffer`, yet both
  measured the same. A rerun with `-XX:-EliminateLocks` gave the same result, so it is not the JIT removing
  the lock; the cost is in the append itself. Without a measurable gain the rule was removed.

## `String` methods

| JDK method | Case | JDK (µs) | ph-commons (µs) | Factor | Verdict |
|---|---|---:|---:|---:|---|
| `replace(char,char)` | character occurs | 2.60 | 2.60 | 1.0 | keep (see below) |
| `replace(char,char)` | character does not occur | 1.44 | 0.52 | 2.8 | keep |
| `replace(CharSequence,CharSequence)` | 2 to 3 characters | 8.0 | 6.9 | 1.2 | **removed** |
| `replaceAll(String,String)` | literal pattern | 17.3 | 6.9 | 2.5 | keep |
| `replaceFirst(String,String)` | regular expression | 1.06 | - | - | keep |
| `split(String)` | `","` | 1.32 | 1.41 | 0.9 | keep (see below) |
| `split(String)` | `", "` | 3.9 | 1.6 | 2.5 | keep |

The ph-commons methods are `StringReplace.replaceAll` and `StringHelper.getExplodedArray` / `getExploded`.

* `replace(char,char)`: `StringReplace.replaceAll (String, char, char)` calls `String.replace` itself after an
  `indexOf` check, so it only wins when the character does not occur. Kept for that and for `null` safety.
* `replace(CharSequence,CharSequence)` has not used regular expressions since Java 9. The difference is small
  and not consistent; the Javadoc of `StringReplace.replaceAll` says the same for Java 17 and 25.
* `replaceAll` and `replaceFirst` compile a new regular expression on every call. There is no `replaceFirst`
  in ph-commons, hence the message points to a cached `Pattern` from `RegExCache` (ph-cache).
* `split` has a fast path for a single separator character that is not a regular expression meta character,
  but every other separator goes through a regular expression. A signature cannot tell the two apart, and
  `split` also drops trailing empty tokens, so the rule stays.

## Rules that are not about performance

* Wrapper constructors such as `new Integer (int)`: deprecated for removal since Java 16, also reported by the
  bundled `jdk-deprecated` signatures. `BigDecimal (double)` is not deprecated but gives surprising values.
* `readUTF` / `writeUTF`: modified UTF-8 with a limit of 65535 bytes; use `StreamHelper.readSafeUTF` /
  `writeSafeUTF`.

## Not measured

Java 21 and later replaced `synchronized` with internal locks in several `java.io` classes, so the I/O
numbers may differ there.
