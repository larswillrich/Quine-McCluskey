# Quine-McCluskey

A small Java library for working with propositional (boolean) expressions:
converting them into disjunctive normal form (DNF), simplifying them, factorising
them and enumerating variable assignments that satisfy them.

The project is a work in progress and is mainly an experiment with
boolean-expression transformations, including fairly large expressions.

## Features

- **DNF conversion** via [jbool_expressions](https://github.com/bpodgursky/jbool_expressions)
  (`JBoolExpressionDNFCreator.run`).
- **Simplification** of expressions (`JBoolExpressionDNFCreator.simplify`).
- **Factorisation** of nested expressions into a flatter DNF-like form
  (`Factoriser.find`).
- **De Morgan** transformation of negated bracket groups
  (`DeMorgan.applyDeMorganIfNegativeCondition`).
- **Assignment enumeration** through a recursive search over the condition
  (`CanonicalDNFFinder.find`).
- A **custom expression syntax** with compact operators, converted to and from
  the jbool_expressions syntax by `TermConverter`.

> `DNFCreatorByQuineMcCluskey.run` is a placeholder for a future
> Quine-McCluskey implementation. It currently returns `null`.

## Expression syntax

| Symbol | Meaning |
|--------|---------|
| `+`    | AND     |
| `/`    | OR      |
| `-`    | NOT     |
| `(` `)`| grouping |

Variables are plain identifiers such as `A`, `M016` or `P15`. Examples:

| Input         | Meaning                       |
|---------------|-------------------------------|
| `A+(B/C)`     | A and (B or C)                |
| `(A/-B)+C`    | (A or not B) and C            |
| `-(A+B)`      | not (A and B)                 |

Spaces are ignored by the factorising code.

## Usage

The classes are plain static utilities in the package `com.quinemccluskey`:

```java
import com.quinemccluskey.Factoriser;
import com.quinemccluskey.JBoolExpressionDNFCreator;

// DNF: A+(B/C) becomes a logically equivalent OR of ANDs, e.g. A+B/A+C
String dnf = JBoolExpressionDNFCreator.run("A+(B/C)");

// Simplified form of the same expression
String simplified = JBoolExpressionDNFCreator.simplify("A+(B/C)");

// Factorisation of nested brackets; the second argument is the recursion level (start with 0)
String factorised = Factoriser.find("(A/-B)+C", 0);
```

Results are logically equivalent to the input. The exact string form depends on
the underlying library and is not guaranteed to be stable.

## Project structure

```
.
├── build.gradle                      Gradle build (Java plugin, dependencies)
├── settings.gradle                   Gradle project name
├── gradle/wrapper/                   Gradle wrapper configuration
├── gradlew, gradlew.bat              Gradle wrapper scripts
└── src
    ├── main/java/com/quinemccluskey
    │   ├── JBoolExpressionDNFCreator.java   DNF conversion and simplification
    │   ├── Factoriser.java                  Recursive factorisation of bracket groups
    │   ├── DeMorgan.java                    De Morgan for negated bracket groups
    │   ├── CanonicalDNFFinder.java          Enumeration of satisfying assignments
    │   ├── TermConverter.java               Custom syntax <-> jbool syntax
    │   └── DNFCreatorByQuineMcCluskey.java  Placeholder for the QMC algorithm
    └── test/java/com/quinemccluskey        JUnit 4 tests for the classes above
```

## Prerequisites

- **JDK 8 or newer** (the build targets Java 8 bytecode).
- No global Gradle installation is needed if the wrapper is used.

## Build and test

```sh
./gradlew build      # compile and run the tests
./gradlew test       # tests only
```

On Windows use `gradlew.bat`.

The wrapper JAR (`gradle/wrapper/gradle-wrapper.jar`) is not part of the
repository. If `./gradlew` reports a missing JAR, generate it once with a
locally installed Gradle 8.x:

```sh
gradle wrapper --gradle-version 8.10.2
```

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| jbool_expressions | 1.8 | Expression parsing, DNF and simplification |
| commons-lang3 | 3.18.0 | String utilities |
| Guava | 33.3.1-jre | Splitting strings |
| JUnit (test) | 4.13.2 | Unit tests |

## Known limitations

- `DNFCreatorByQuineMcCluskey.run` is not implemented and returns `null`.
- The test for the very large `timeOutCondition` input in `FactoriserTest` is
  commented out, and the large input is unused in `CanonicalDNFFinderTest`. The
  names suggest these inputs were too slow, so performance on them is unverified.
- Before parsing, `+`, `/` and `-` are translated to `&`, `|` and `!`. Input
  must not contain `&`, `|` or `!` directly, because they would be read as
  jbool operators.

## License

No license has been chosen yet, so no license file is included.
