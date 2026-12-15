# Design rationale

## 1. Problem, scope, workflow

Workflow: **Configured -> Recorded -> Validated -> Calculated and reported.**

* *Configured*: Gradebook.addAssessment (unique ids, positive max and weight, total never above
  the required total).
* *Recorded*: recordScore, replace by recording again, markMissing, or CsvScoreImporter.
* *Validated*: range checks at the moment of recording; the weight total rule at calculation.
* *Calculated and reported*: Gradebook.calculate(policy) returns an immutable ResultReport;
  ReportFormatter turns it into text.

Out of scope: persistence, GUI, quoted CSV fields, multiple courses, concurrency (see §9).

## 2. UML

```mermaid
classDiagram
    class Gradebook {
        -requiredTotalWeight: BigDecimal
        -assessments: LinkedHashMap~String,Assessment~
        -scoresByLearner: TreeMap~String,Map~
        +addAssessment(Assessment)
        +addLearner(String)
        +recordScore(String,String,BigDecimal)
        +markMissing(String,String)
        +scoreOf(String,String) Score
        +isConfigurationComplete() boolean
        +calculate(CalculationPolicy) ResultReport
    }
    class Assessment {<<record>> id; category; maxScore; weight}
    class Score {<<sealed interface>> MISSING}
    class Recorded {<<record>> value}
    class Missing {<<record>>}
    class LearnerRecord {<<record>> learnerId; scores}
    class CalculationPolicy {<<interface>> name(); description(); calculate(LearnerRecord, List~Assessment~)}
    class WeightedPolicy
    class MissingWorkRule {<<enum>> COUNT_AS_ZERO; EXCLUDE}
    class RoundingRule {<<record>> scale; mode}
    class DropLowestRule {<<record>> category; count}
    class ResultReport {<<record>>}
    class LearnerResult {<<record>>}
    class LineItem {<<record>>}
    class LineStatus {<<enum>>}
    class ReportFormatter {<<interface>> format(ResultReport)}
    class TextReportFormatter
    class PolicyComparison {<<record>> reports}
    class ComparisonTableFormatter
    class CsvScoreImporter {<<utility>>}
    class SyntheticData {<<utility>>}

    Score <|.. Recorded
    Score <|.. Missing
    CalculationPolicy <|.. WeightedPolicy
    ReportFormatter <|.. TextReportFormatter
    Gradebook o-- Assessment
    Gradebook ..> LearnerRecord : snapshots
    Gradebook ..> CalculationPolicy : uses
    Gradebook ..> ResultReport : returns
    WeightedPolicy *-- MissingWorkRule
    WeightedPolicy *-- RoundingRule
    WeightedPolicy *-- DropLowestRule
    ResultReport *-- LearnerResult
    LearnerResult *-- LineItem
    LineItem --> Score
    LineItem --> LineStatus
    LearnerRecord --> Score
    TextReportFormatter ..> ResultReport
    PolicyComparison o-- ResultReport
    PolicyComparison ..> Gradebook : calculates via
    ComparisonTableFormatter ..> PolicyComparison
    CsvScoreImporter ..> Gradebook
```

## 3. Who owns which rule

| Rule | Owner | Why there |
|---|---|---|
| Id format, max > 0, weight > 0 | Assessment (compact constructor) | An invalid Assessment can never exist (Information Expert). |
| Weights never exceed total; exactly total before calculating | Gradebook | It holds the whole collection, so only it can add them up. |
| Score in [0, max]; ids exist; atomic rejection | Gradebook | It knows both the learner and the assessment's maximum. |
| Missing is not zero | Score (sealed: Recorded / Missing) | The type system forces every switch to handle both. |
| What a missing result is worth | MissingWorkRule | Strategy; no if (policy == …) anywhere else. |
| Which results to drop | DropLowestRule | Selection logic is separate from arithmetic. |
| The one rounding step | RoundingRule, applied once in WeightedPolicy.calculate | Single documented boundary. |
| Wording and layout | ReportFormatter | Presentation cannot change a grade (low coupling). |
| Row by row import validation, reporting every rejection | CsvScoreImporter | Parsing is not the Gradebook's job; the Gradebook still enforces the real rules. |

SOLID/GRASP in the actual code: *Single responsibility* (formatter, importer, policy, gradebook
are separate); *Open/closed* (CalculationPolicy, ReportFormatter, new MissingWorkRule
constants extend behaviour without editing Gradebook); *Dependency inversion* (Gradebook
depends on the CalculationPolicy interface); *Information Expert*, *Protected Variations*,
*Pure Fabrication* (CsvScoreImporter).

## 4. Invariants and how they are kept

1. **Weights satisfy the total rule.** addAssessment rejects any addition that would exceed the
   total; calculate throws `IllegalStateException` unless the total is exactly reached
   (compareTo, so 100 equals 100.00).
2. **Scores stay in range; missing is separate from zero.** Score.Recorded rejects negatives,
   Gradebook.recordScore rejects above maximum values, and Score.MISSING is a different type.
   A pair never recorded reads as missing.
3. **Rounding at one boundary, and nowhere else.** The weighted sum is kept as one *exact*
   fraction: numerator over denominator, both `BigDecimal`, updated only with multiplication and
   addition (n/d + w*e/m = (n*m + w*e*d)/(d*m)). RoundingRule.round then calls
   BigDecimal.divide(denominator, scale, mode), which rounds the true quotient exactly once.
   Line items and counted weights are never rounded, and drop lowest compares fractions by
   cross multiplication (also exact). *Why not just divide at 34 digits?* A sum of rounded
   quotients can land a hair below a value that is mathematically an exact tie (84.95), which then
   rounds the wrong way. Exact arithmetic removes that failure mode by construction, and
   OracleTest checks it (see §10).
4. **Invalid import reports every rejected row without corrupting valid records.** Each row is
   validated by the Gradebook before it changes anything; failures are collected with line number
   and reason and the loop continues.
5. **Failed calls change nothing.** Every Gradebook mutator checks first and mutates last.

## 5. Collections and iteration order

* assessments: LinkedHashMap<String, Assessment>: O(1) lookup by id **and** insertion order,
  so reports list assessments in the order the instructor configured them.
* scoresByLearner: TreeMap<String, Map<String, Score>>: learners come out sorted by id,
  so report order never depends on hashing or insertion order. The inner map is a HashMap
  because nothing iterates it; reports iterate the assessment list and look scores up by key.
* Keys are String ids (immutable, validated by Ids). Values handed out are List.copyOf or
  unmodifiable copies (assessments(), learnerIds(), LearnerRecord.scores(), report lists), so callers
  cannot reach the Gradebook's internals.
* Alternative considered: a HashMap for learners would be marginally faster but makes report
  order unstable; a List<Assessment> would make lookup O(n) and allow duplicate ids by accident.

## 6. Patterns and why

* **Strategy** (CalculationPolicy, MissingWorkRule): the requirement is to compare calculation
  policies without conditionals spread across entities. Collaborators: Gradebook ->
  CalculationPolicy -> WeightedPolicy -> rule objects. Main compares three policies on the same
  Gradebook. *Alternative*: a switch on a policy enum inside the calculator. *Cost*: more types;
  accepted because adding a rule touches no existing class.
* **Policy comparison** (PolicyComparison, ComparisonTableFormatter): an immutable snapshot of
  several ResultReports from one Gradebook. It holds no grading rules (it only runs each Strategy and
  organises the results) and rejects unequal learner sets and repeated policy names.
* **Composition over inheritance**: WeightedPolicy is final and *has* a missing rule, a
  rounding rule and drop rules, rather than a subclass per combination (which would multiply to
  2 × roundings × drops).
* **Factory: deliberately not used.** One CSV row creates one Score. The brief says to consider a
  factory only if import creates several related value objects; it does not, so a factory would add
  a class without removing variation. Score.recorded(...) is the only static creator.
* Not used on purpose: Observer, Singleton, Builder, Visitor. More pattern names would not add
  evidence.

## 7. Change challenge: drop the lowest in one category

Implemented as DropLowestRule, supplied to WeightedPolicy. No existing class was edited except
adding a loop in WeightedPolicy.calculate.

* **When it runs:** per learner, *after* missing work is handled and *before* weights are summed.
  So under COUNT_AS_ZERO a missing quiz is a candidate (and normally the lowest); under EXCLUDE
  it was already removed and is not a candidate.
* **How ties are resolved:** results are ranked by fraction of maximum (so 4/5 beats 7/10). Equal
  fractions are broken by configuration order: the earlier configured assessment is dropped first.
  The candidates arrive in configuration order and List.sort is stable, so the result never depends
  on hash order. (Test: tiesDropTheEarlierConfiguredAssessment.)
* **Weights after a drop:** the dropped assessment's weight leaves the denominator, so remaining
  results are rescaled; with a 5 weight quiz dropped, 95 weight counts and the learner is judged out of 95.
* **Safety:** if a category has no more than count candidates nothing is dropped.
* **Why recorded scores stay unchanged:** (a) the policy receives an immutable LearnerRecord
  snapshot, never the Gradebook's maps; (b) the rule only returns a Set<String> of ids and never
  writes a score; (c) the report keeps each LineItem's original Score and sets
  LineStatus.DROPPED_LOWEST. (Test: recordedScoresAreUnchangedByTheRule.)

## 8. Requirements to test map

| Requirement | Tests |
|---|---|
| A zero contributes zero; missing follows the selected policy | PolicyTest. 0 contributes 0 while missing follows the policy, lineStatuses explain what was included and excluded, ValuesTest. 0 and missing are different values |
| Scores at minimum, maximum and rounding boundaries are stable | GradebookTest. Scores exactly at minimum and maximum are accepted, scores just outside the range, PolicyTest. Minimum and maximum scores, rounding boundary is stable, the rounding mode is the policy choice |
| Rounding occurs once | PolicyTest. Rounding happens only once at the end (33.3 not 33.4) |
| Weights outside the total are rejected before calculation | GradebookTest. Weights above the required total, weights below the total block calculation, an empty configuration cannot be calculated, a non standard required total is honoured |
| Formatting the same immutable report twice is identical | ReportTest. Formatting the same report twice times identical text, equal inputs give equal reports, a report is a snapshot, report collections cannot be modified |
| Report explains included and excluded values; deterministic order | ReportTest. the text explains included and excluded values, learners are not sorted and assessments follow configuration order |
| Invalid import reports every rejected row without corrupting valid records | CsvImportTest. Every rejected row is reported, rejected rows do not corrupt valid records, a rejected duplicate does not overwrite, a rejected for range |
| Change challenge (drop lowest, ties, unchanged scores) | all of DropLowestTest |
| Rejected calls leave state unchanged; encapsulation | GradebookTest. Scores just outside the range, returns assessment list cannot change the Gradebook, ValuesTest. Learner record is a defensive copy |
| Synthetic, repeatable data | SyntheticDataTest |
| Exact arithmetic, ties round half up | OracleTest (20,000 random configurations vs an independent BigInteger implementation; exhaustive search of exact ties with maxima 3, 7, 9) |
| Behaviour under failure (reader dies mid import, forged records, null arguments, a policy that throws) | RobustnessTest |
| Always true properties over 200 seeds (0 to 100%, scores never change, policies agree when nothing is missing, drop counts) | PropertyTest |
| Policy comparison | PolicyComparisonTest |
| The demo runs end to end and is repeatable | MainTest |

## 9. Limitations and trade offs

* **Not thread safe.** Gradebook is single threaded by design; no concurrency evidence is claimed.
* **No persistence.** State lives in memory; CSV is import only.
* **CSV:** no quoted fields, no encoding detection; a duplicate learner/assessment row within one
  import is rejected (first wins), but a later import may replace earlier values (that is the "replace"
  use case).
* **Missing vs never recorded:** both read as missing. A distinct "not yet recorded" state was
  not implemented as extra complexity with no policy difference.
* **BigDecimal equality is scale sensitive** (2.0 is not 2.00), so tests compare via toPlainString
  or compareTo, and Gradebook totals use compareTo.
* **Drop lowest assumes comparable results within a category.** Unequal weights in one category are
  allowed; the dropped assessment's own weight leaves the total.
* **Exact fractions grow.** The denominator is the product of the counted maximum scores. For a
  realistic course (a few dozen assessments with maximums up to a few hundred) that is a few hundred
  digits at worst and effectively instant; a course with thousands of assessments would want a common
  denominator (least common multiple) instead.
* **Huge or extreme numbers are not specially handled.** A BigDecimal such as 1E+1000000 is a legal
  score if the maximum allows it. The import is meant for ordinary marks.
* **Remaining coverage gaps:** UncheckedIOException in CsvScoreImporter.importText cannot happen with a
  StringReader, and a few defensive null checks are exercised through one path only. Concurrency and
  performance are not part of this design, so no evidence is claimed for them.
* **Possible extensions:** immutable snapshot export (reports already are immutable), a CSV report
  formatter, per policy comparison as its own class.

## 10. Verification evidence

Numbers below were produced on the final code with JDK 27, JUnit 5 and JaCoCo 0.8.15. Rerun them
with ./mvnw verify (JaCoCo HTML report in target/site/jacoco) and python3 scripts/mutation_check.py (mutation_check.py was generated by Claude AI).

* **Tests:** 78 automated tests in 12 classes, all passing.
* **Coverage:** 99.3% of lines and 98.3% of branches in edu.cssd2101.project.result_finder. Coverage shows what ran,
  not what is checked, so it is paired with the next two items.
* **Mutation check:** scripts/mutation_check.py plants 22 deliberate bugs one at a time (wrong rounding
  mode, >= for > at the maximum and weight total boundaries, missing stored as zero, drop lowest
  dropping the highest, duplicate rows accepted, a snapshot that shares the caller's map, and so on).
  **All 22 are caught.** The first run killed 20: one survivor exposed a real missing test
  (LineStatus.isIncluded), which was added; the other was an *equivalent mutant* (changing == 0 to
  >= 0 in Gradebook.isConfigurationComplete cannot change behaviour because addAssessment already
  prevents the total from exceeding the requirement), so it was replaced with a non equivalent mutation.
* **Independent oracle:** OracleTest recomputes results with a separate exact BigInteger implementation
  and compares them across 20,000 random configurations, then enumerates every exact rounding tie in a
  three assessment search space and checks each rounds half up. Before the exact fraction rewrite the
  34 digit version also passed these (no failure was found), so the rewrite is a *proof by construction*
  improvement rather than a bug fix; the tests would catch a regression either way.
* **Failure injection:** a Reader that throws mid import, forged LearnerRecords, a policy that throws
  during calculate (the Gradebook stays usable and unchanged), null arguments.
* **Defects the process found in my own tests:** one property test assumed a "drop 2" rule would drop one
  result from a two quiz category. The code was right (the contract says a category never vanishes) and the
  test expectation was wrong; the test was corrected.
