#!/usr/bin/env python3
"""Hand-rolled mutation check: plant one deliberate bug at a time and confirm the tests fail.

For each mutation the script copies the project to a temporary folder, edits one line of production
code, runs the test command and expects it to FAIL ("killed"). A mutation whose tests still pass
"survived", which means a missing or weak test.

Usage (from the project root):  python3 scripts/mutation_check.py
Override the test command with the TEST_CMD environment variable (default: ./mvnw -q -B test).
"""
import os
import shutil
import subprocess
import sys
import tempfile

SRC = "src/main/java/edu/cssd2102/project/result_finder/"
# (id, file, text to find, replacement, what the bug is)
# Note: changing "== 0" to ">= 0" in Gradebook.isConfigurationComplete is an EQUIVALENT mutant:
# addAssessment already guarantees the total never exceeds the requirement, so the two conditions
# can never differ. It is deliberately not listed.
MUTATIONS = [
    ("M01", "MissingWorkRule.java", "return Optional.of(BigDecimal.ZERO);", "return Optional.empty();", "COUNT_AS_ZERO behaves like EXCLUDE"),
    ("M02", "RoundingRule.java", "new RoundingRule(1, RoundingMode.HALF_UP)", "new RoundingRule(1, RoundingMode.HALF_DOWN)", "wrong default rounding mode"),
    ("M03", "RoundingRule.java", "numerator.divide(denominator, scale, mode)", "numerator.divide(denominator, scale + 1, mode)", "wrong number of decimals"),
    ("M04", "Gradebook.java", "points.compareTo(assessment.maxScore()) > 0", "points.compareTo(assessment.maxScore()) >= 0", "maximum score wrongly rejected"),
    ("M05", "Gradebook.java", "totalWeight().add(assessment.weight()).compareTo(requiredTotalWeight) > 0", "totalWeight().add(assessment.weight()).compareTo(requiredTotalWeight) >= 0", "weight total boundary off by one"),
    ("M06", "Gradebook.java", "return totalWeight().compareTo(requiredTotalWeight) == 0;", "return totalWeight().compareTo(requiredTotalWeight) <= 0;", "weights below total accepted as complete"),
    ("M07", "Gradebook.java", "if (!isConfigurationComplete()) {", "if (false) {", "calculation allowed with incomplete weights"),
    ("M08", "Gradebook.java", "learner.put(assessmentId, Score.MISSING);", "learner.put(assessmentId, Score.recorded(BigDecimal.ZERO));", "missing stored as zero"),
    ("M09", "Gradebook.java", "new TreeMap<>()", "new java.util.HashMap<>()", "learner order no longer sorted"),
    ("M10", "DropLowestRule.java", "inCategory.size() <= count", "inCategory.size() < count", "category can vanish completely"),
    ("M11", "DropLowestRule.java", "dropped.add(inCategory.get(i).assessment().id());", "dropped.add(inCategory.get(inCategory.size() - 1 - i).assessment().id());", "drops the highest instead of the lowest"),
    ("M12", "WeightedPolicy.java", "statuses.put(a.id(), LineStatus.MISSING_SUBSTITUTED);", "statuses.put(a.id(), LineStatus.COUNTED);", "report hides substituted values"),
    ("M13", "WeightedPolicy.java", "if (dropped.contains(c.assessment().id())) {\n                continue;", "if (false) {\n                continue;", "dropped scores still counted"),
    ("M14", "WeightedPolicy.java", "if (r.value().compareTo(a.maxScore()) > 0) {", "if (false) {", "forged over-maximum score accepted"),
    ("M15", "Score.java", "if (value.signum() < 0) {", "if (value.signum() <= 0) {", "zero rejected as a score"),
    ("M16", "LearnerRecord.java", "scores = Collections.unmodifiableMap(copy);", "scores = Collections.unmodifiableMap(scores);", "snapshot shares the caller's map"),
    ("M17", "CsvScoreImporter.java", 'text.toUpperCase(Locale.ROOT).equals("MISSING")', 'text.toUpperCase(Locale.ROOT).equals("MISSINGX")', "MISSING keyword not recognised"),
    ("M18", "CsvScoreImporter.java", "if (earlier != null) {", "if (false) {", "duplicate rows accepted"),
    ("M19", "CsvScoreImporter.java", "firstSeen.put(key, lineNumber);", "", "duplicates never detected"),
    ("M20", "TextReportFormatter.java", 'case Score.Missing m -> "MISSING";', 'case Score.Missing m -> "0";', "report shows missing as 0"),
    ("M21", "PolicyComparison.java", "if (!names.add(r.policyName())) {", "if (false) {", "duplicate policy names accepted"),
    ("M22", "LineStatus.java", "return this == COUNTED || this == MISSING_SUBSTITUTED;", "return this == COUNTED;", "substituted values reported as excluded"),
]

def main():
    test_cmd = os.environ.get("TEST_CMD", "./mvnw -q -B test")
    root = os.getcwd()
    survived = []
    for ident, name, old, new, bug in MUTATIONS:
        work = tempfile.mkdtemp()
        try:
            shutil.copytree(root, work, dirs_exist_ok=True, ignore=shutil.ignore_patterns("target", "out", ".git"))
            path = os.path.join(work, SRC, name)
            text = open(path, encoding="utf-8").read()
            if old not in text:
                print(f"{ident}  CANNOT APPLY ({name}): pattern not found"); survived.append(ident); continue
            open(path, "w", encoding="utf-8").write(text.replace(old, new, 1))
            result = subprocess.run(test_cmd, shell=True, cwd=work, capture_output=True, text=True)
            killed = result.returncode != 0
            print(f"{ident}  {'killed  ' if killed else 'SURVIVED'}  {name}: {bug}")
            if not killed:
                survived.append(ident)
        finally:
            shutil.rmtree(work, ignore_errors=True)
    print(f"\n{len(MUTATIONS) - len(survived)} of {len(MUTATIONS)} mutations killed")
    sys.exit(1 if survived else 0)

if __name__ == "__main__":
    main()
