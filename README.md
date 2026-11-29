# Quine-McCluskey

A small Java library for working with propositional (boolean) expressions:
converting them into disjunctive normal form (DNF), simplifying them, computing
minimal DNFs with the Quine-McCluskey method, factorising them and enumerating
variable assignments that satisfy them.

The project is a work in progress and is mainly an experiment with
boolean-expression transformations, including fairly large expressions.

## Features

- **DNF conversion** via [jbool_expressions](https://github.com/bpodgursky/jbool_expressions)
  (`JBoolExpressionDNFCreator.run`).
- **Simplification** of expressions (`JBoolExpressionDNFCreator.simplify`).
- **Minimal DNF with Quine-McCluskey** (`DNFCreatorByQuineMcCluskey.run`): builds
  the truth table, computes all prime implicants and selects a cover (essential
  prime implicants first, then greedily). Results are sorted, so the output is
  deterministic. Constant results are returned as `true` or `false`. Up to 16
  variables are supported.
- **Evaluation** of an expression for a given assignment
  (`DNFCreatorByQuineMcCluskey.evaluate`).
- **Factorisation** of nested expressions into a flatter DNF-like form
  (`Factoriser.find`).
- **De Morgan** transformation of negated bracket groups
  (`DeMorgan.applyDeMorganIfNegativeCondition`).
- **Assignment enumeration** through a recursive search over the condition
  (`CanonicalDNFFinder.find`).
- A **custom expression syntax** with compact operators, converted to and from
  the jbool_expressions syntax by `TermConverter`.
- A **command line tool** (`com.quinemccluskey.Main`) that prints the DNF,
  simplified, factorised and minimal forms of one expression.

## Expression syntax

| Symbol | Meaning |
|--------|---------|
| `+`    | AND (binds tighter than OR) |
| `/`    | OR      |
| `-`    | NOT (applies to the following variable or bracket group) |
| `(` `)`| grouping |

Variables are identifiers such as `A`, `M016` or `P15`. Examples:

| Input         | Meaning                       |
|---------------|-------------------------------|
| `A+(B/C)`     | A and (B or C)                |
| `(A/-B)+C`    | (A or not B) and C            |
| `-(A+B)`      | not (A and B)                 |

Spaces are ignored by the Quine-McCluskey code and by the command line tool.

## Usage

### Library

The classes are plain static utilities in the package `com.quinemccluskey`:

```java
import com.quinemccluskey.DNFCreatorByQuineMcCluskey;
import com.quinemccluskey.Factoriser;
import com.quinemccluskey.JBoolExpressionDNFCreator;

// DNF: A+(B/C) becomes a logically equivalent OR of ANDs, e.g. A+B/A+C
String dnf = JBoolExpressionDNFCreator.run("A+(B/C)");

// Simplified form of the same expression
String simplified = JBoolExpressionDNFCreator.simplify("A+(B/C)");

// Minimal DNF with Quine-McCluskey: "(A/-B)+C" gives "-B+C/A+C"
String minimal = DNFCreatorByQuineMcCluskey.run("(A/-B)+C");

// Factorisation of nested brackets; the second argument is the recursion level (start with 0)
String factorised = Factoriser.find("(A/-B)+C", 0);
```

Results are logically equivalent to the input. The exact string form of the
jbool-based methods depends on the underlying library and is not guaranteed to
be stable.

### Command line

After `./gradlew installDist` (or with `./gradlew run --args='...'`):

```sh
./gradlew run --args='(A/-B)+C'
```

Output:

```
DNF:        ...
Simplified: ...
Factorised: ...
Minimal:    -B+C/A+C
```

Invalid expressions are reported on standard error with exit code 1. Wrong
arguments print the usage and exit with code 2.

## Project structure

```
.
├── .github
│   ├── workflows/ci.yml                     GitHub Actions: build and test on push and pull requests
│   └── dependabot.yml                       Weekly dependency updates (Gradle and GitHub Actions)
├── build.gradle                             Gradle build (Java and application plugin, dependencies)
├── settings.gradle                          Gradle project name
├── gradle/wrapper/                          Gradle wrapper configuration
├── gradlew, gradlew.bat                     Gradle wrapper scripts
└── src
    ├── main/java/com/quinemccluskey
    │   ├── Main.java                        Command line tool
    │   ├── JBoolExpressionDNFCreator.java   DNF conversion and simplification
    │   ├── DNFCreatorByQuineMcCluskey.java  Minimal DNF (Quine-McCluskey) and evaluation
    │   ├── Factoriser.java                  Recursive factorisation of bracket groups
    │   ├── DeMorgan.java                    De Morgan for negated bracket groups
    │   ├── CanonicalDNFFinder.java          Enumeration of satisfying assignments
    │   └── TermConverter.java               Custom syntax <-> jbool syntax
    └── test/java/com/quinemccluskey        JUnit 4 tests for the classes above
```

## Prerequisites

- **JDK 8 or newer** (the build targets Java 8 bytecode).
- No global Gradle installation is needed if the wrapper is used.

## Build and test

```sh
./gradlew build      # compile and run the tests
./gradlew test       # tests only
./gradlew run --args='A+(B/C)'   # run the command line tool
```

On Windows use `gradlew.bat`.

The wrapper JAR (`gradle/wrapper/gradle-wrapper.jar`) is not part of the
repository. If `./gradlew` reports a missing JAR, generate it once with a
locally installed Gradle 8.x:

```sh
gradle wrapper --gradle-version 8.10.2
```

### Tests

- `DNFCreatorByQuineMcCluskeyTest`: exact results for known expressions
  (distribution, XOR, redundant terms, tautology and contradiction), an
  equivalence check of the result against the input for every assignment,
  evaluation, and rejection of malformed input and of too many variables.
- `QuineMcCluskeyTest`, `FactoriserTest`, `CanonicalDNFFinderTest`: tests for
  the jbool-based DNF, factorisation and assignment enumeration.

### Continuous integration

`.github/workflows/ci.yml` runs `gradle build` on JDK 17 for every push and
pull request. Gradle 8.10.2 is installed by the workflow because the wrapper
JAR is not committed.

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| jbool_expressions | 1.8 | Expression parsing, DNF and simplification |
| commons-lang3 | 3.18.0 | String utilities |
| Guava | 33.3.1-jre | Splitting and joining strings |
| JUnit (test) | 4.13.2 | Unit tests |

Dependabot checks the Gradle and GitHub Actions versions weekly.

## Known limitations

- `DNFCreatorByQuineMcCluskey.run` supports at most 16 variables, because the
  truth table has 2^n rows. The cover step is greedy after the essential prime
  implicants, so the result is minimal in the usual textbook cases but not
  guaranteed to be globally minimal.
- The test for the very large `timeOutCondition` input in `FactoriserTest` is
  commented out, and the large input is unused in `CanonicalDNFFinderTest`. The
  names suggest these inputs were too slow, so performance on them is unverified.
- Before parsing, `+`, `/` and `-` are translated to `&`, `|` and `!` for the
  jbool-based methods. Input must not contain `&`, `|` or `!` directly, because
  they would be read as jbool operators. The Quine-McCluskey parser rejects
  them with an error message.

## License

No license has been chosen yet, so no license file is included.
