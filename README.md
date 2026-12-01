# Synthetic Course Results Analyzer

CSSD 2101 project. Configure assessment rules, keep **missing work distinct from zero**, calculate
weighted results under an explicit policy, and print a report that explains every included and
excluded value. All data is invented (SYN-001, seeded random scores). No real student records.

## Build and run

Requires JDK 21 or newer. From a clean checkout:

```
./mvnw verify                 # compile, run all tests, JaCoCo report in target/site/jacoco
./mvnw javadoc:javadoc        # API docs, doclint=all, warnings fail the build
python3 scripts/mutation_check.py   # plants 22 deliberate bugs; every one must be caught by the tests
./mvnw -q compile exec:java   # run the demo
./mvnw -q compile exec:java -Dexec.args="data/sample-scores.csv"   # demo + CSV import
```

(Windows: `mvnw.cmd`.) The demo prints the import rejections, an explained report under a
drop-lowest policy, and a comparison table of three policies.

## Use of the API

```java
Gradebook book = new Gradebook(new BigDecimal("100"));
book.addAssessment(new Assessment("Q1", "quiz", new BigDecimal("10"), new BigDecimal("50")));
book.addAssessment(new Assessment("FINAL", "exam", new BigDecimal("100"), new BigDecimal("50")));
book.addLearner("SYN-001");
book.recordScore("SYN-001", "Q1", new BigDecimal("0"));   // a real zero
book.markMissing("SYN-001", "FINAL");                      // not a zero

CalculationPolicy policy = new WeightedPolicy("exclude", MissingWorkRule.EXCLUDE,
        RoundingRule.ONE_DECIMAL_HALF_UP, List.of(new DropLowestRule("quiz", 1)));
ResultReport report = book.calculate(policy);              // IllegalStateException if weights != 100
System.out.println(new TextReportFormatter().format(report));
```

CSV import (learner_id,assessment_id,score; empty or MISSING = missing):
CsvScoreImporter.importText(book, csv) returns accepted count plus every rejected row.

Policy comparison: PolicyComparison.of(book, List.of(policyA, policyB)), printed with
ComparisonTableFormatter.

## Documents

* **docs/DESIGN.md:** UML, responsibilities, collections, patterns, change challenge, trade-offs,
  requirements-to-test map, limitations.
* **docs/CONTRIBUTION_RECORD.md:** individual contribution and permitted-assistance record (**you
  must complete this yourself**).

## Layout

src/main/java/edu/cssd2101/project, src/test/.../project (12 test classes,
78 tests), scripts/mutation_check.py, data/sample-scores.csv, .github/workflows/ci.yml.
