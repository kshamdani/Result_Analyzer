# Contribution and assistance record

**Team:** individual project (one member).

**Permitted assistance:** AI assistance (Claude, Anthropic) was used to create the python test file, as well as creating a diagram for the initial structure of the project, as mentioned in the design document.

**Source reuse:** the Maven setup (plugin versions, mvnw, Javadoc/JaCoCo configuration) follows my Lab 4
project. No other lab code is reused.

## My contribution

**Decisions I made or changed after reviewing the generated design:**
* Score is a sealed interface (Recorded / Missing), so missing work can never be confused with zero.
* Policies use composition: WeightedPolicy holds a MissingWorkRule, a RoundingRule and DropLowestRule`s, instead of one subclass per combination.
* Strategy is used for comparing policies. A Factory was deliberately not used, because one CSV row creates one Score.
* Drop lowest ranks by fraction of maximum, resolves ties by configuration order, and never drops a whole category.
* A result that was never recorded reads as missing. A duplicate row inside one import is rejected (first wins), and an import may only touch learners that already  exist.
* Collections: LinkedHashMap for assessments, TreeMap for learners, for stable report order.
* The weighted sum is kept as one exact fraction and rounded once. The first version summed 34 digit quotients; I replaced it with exact arithmetic after auditing it.

**Things I tested or debugged myself, with evidence:**
* 78 tests pass. JaCoCo 0.8.15 shows 99.3% line and 98.3% branch coverage.
* Javadoc with -Xdoclint:all -Werror is clean.
* An independent exact-arithmetic oracle matched the code on 20,000 random configurations.
  An exhaustive search of 54,304 exact rounding ties found no wrong rounding in the first
  version, so the exact fraction rewrite was not a bug fix.
* A mutation check planted 22 deliberate bugs. 20 were caught at first. One survivor exposed a
  missing test (LineStatus.isIncluded), which was added. The other was an equivalent mutant
  (== 0 to >= 0 in isConfigurationComplete; addAssessment already prevents the total
  from exceeding the requirement), so it was replaced.

**Changes I made to the design rationale (and why):**
* Rewrote the rounding section (exact fractions, one division, why 34 digits was dropped).
* Added PolicyComparison and ComparisonTableFormatter to the UML and pattern sections.
* Added a requirements to test map for the new tests, a limitations section (fraction growth, extreme numbers, remaining coverage gaps) and a verification-evidence section.

**Issues/branches/commits/review evidence (links):**
* Everything is evident on the GitHub Repo. https://github.com/kshamdani/Result_Analyzer

## Phase task records

| Phase | What I did | Evidence |
|---|---|---|
| 1. Define | Read the course addendum and my written outline, and turned them into a scope, invariants, and success criteria. | `docs/DESIGN.md` §1, §4 |
| 2. Design | Claude AI produced a UML class diagram (Mermaid), a rule ownership table, a collections comparison, and a pattern justification. I then used those as a starting point to create the initial structure of the project. | `docs/DESIGN.md` §2–§7 |
| 3. Implement | Wrote the production code and tests in stages. I first got the basic logic to work before adding more complex ideas. Then revised it with exact arithmetic, hardening, and the policy comparison extension. | `src/main/java/`, `src/test/java/` |
| 4. Validate | Measured coverage, ran the oracle test, property tests, and mutation check, and wrote the limitations section. | `docs/DESIGN.md` §9–§10, `scripts/mutation_check.py` |
