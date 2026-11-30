/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Differential test: the production code is compared with a deliberately different, independent
 * implementation that uses exact BigInteger fractions and one HALF_UP rounding at the end. Random
 * configurations use awkward maximums (3, 7, 9, 11, 13) and decimal weights so that many true
 * results land exactly on a rounding tie.
 */
class OracleTest {

    /** Exact non negative fraction with a positive denominator. */
    private record Fraction(BigInteger num, BigInteger den) {
        static Fraction of(BigDecimal v) {
            BigInteger unscaled = v.unscaledValue();
            return v.scale() >= 0
                    ? new Fraction(unscaled, BigInteger.TEN.pow(v.scale()))
                    : new Fraction(unscaled.multiply(BigInteger.TEN.pow(-v.scale())), BigInteger.ONE);
        }
        Fraction times(Fraction o) { return new Fraction(num.multiply(o.num), den.multiply(o.den)); }
        Fraction dividedBy(Fraction o) { return new Fraction(num.multiply(o.den), den.multiply(o.num)); }
        Fraction plus(Fraction o) {
            return new Fraction(num.multiply(o.den).add(o.num.multiply(den)), den.multiply(o.den));
        }
    }

    /** Percent to one decimal, HALF_UP, from exact fractions. */
    private static String oracle(List<BigDecimal[]> counted /* {weight, earned, max} */) {
        Fraction weighted = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        Fraction weight = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        for (BigDecimal[] c : counted) {
            Fraction w = Fraction.of(c[0]);
            weighted = weighted.plus(w.times(Fraction.of(c[1])).dividedBy(Fraction.of(c[2])));
            weight = weight.plus(w);
        }
        if (weight.num.signum() == 0) {
            return "none";
        }
        Fraction pct = weighted.times(new Fraction(BigInteger.valueOf(100), BigInteger.ONE)).dividedBy(weight);
        // HALF_UP at one decimal: floor((20 * num + den) / (2 * den)) tenths, because num,den >= 0
        BigInteger tenths = pct.num.multiply(BigInteger.valueOf(20)).add(pct.den)
                .divide(pct.den.multiply(BigInteger.TWO));
        BigInteger[] qr = tenths.divideAndRemainder(BigInteger.TEN);
        return qr[0] + "." + qr[1];
    }

    @Test
    void productionMatchesTheExactOracleOnRandomConfigurations() {
        Random random = new Random(20261128L);
        int[] maxima = {3, 7, 9, 11, 13};
        int mismatches = 0;
        for (int round = 0; round < 20_000; round++) {
            int n = 2 + random.nextInt(5);
            // weights in hundredths that sum to exactly 100.00
            int[] cuts = new int[n - 1];
            for (int i = 0; i < cuts.length; i++) cuts[i] = 1 + random.nextInt(9_999);
            java.util.Arrays.sort(cuts);
            Gradebook book = new Gradebook(new BigDecimal("100"));
            List<BigDecimal[]> counted = new ArrayList<>();
            boolean excludeMissing = random.nextBoolean();
            book.addLearner("SYN-001");
            int previous = 0;
            boolean valid = true;
            List<Assessment> made = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int cut = i < n - 1 ? cuts[i] : 10_000;
                if (cut == previous) { valid = false; break; }
                BigDecimal weight = BigDecimal.valueOf(cut - previous, 2);
                previous = cut;
                BigDecimal max = BigDecimal.valueOf(maxima[random.nextInt(maxima.length)]);
                made.add(new Assessment("A" + i, "x", max, weight));
            }
            if (!valid) continue;
            for (Assessment a : made) book.addAssessment(a);
            for (Assessment a : made) {
                if (random.nextInt(6) == 0) {
                    book.markMissing("SYN-001", a.id());
                    if (!excludeMissing) counted.add(new BigDecimal[] {a.weight(), BigDecimal.ZERO, a.maxScore()});
                } else {
                    BigDecimal earned = BigDecimal.valueOf(random.nextInt(a.maxScore().intValue() * 10 + 1), 1);
                    book.recordScore("SYN-001", a.id(), earned);
                    counted.add(new BigDecimal[] {a.weight(), earned, a.maxScore()});
                }
            }
            MissingWorkRule rule = excludeMissing ? MissingWorkRule.EXCLUDE : MissingWorkRule.COUNT_AS_ZERO;
            String actual = Fixtures.finalOf(book.calculate(Fixtures.policy(rule)), "SYN-001");
            String expected = oracle(counted);
            if (!expected.equals(actual)) {
                mismatches++;
                if (mismatches <= 3) System.out.println("MISMATCH expected " + expected + " actual " + actual);
            }
        }
        assertEquals(0, mismatches);
    }

    /**
     * Enumerates three assessment configurations with mixed maximums (3, 7 and 9) and keeps only
     * those whose exact answer is a rounding tie. Each of those is rounded up, never down.
     */
    @Test
    void exactRoundingTiesAreAlwaysRoundedHalfUp() {
        int ties = 0;
        for (int w1 = 100; w1 < 9_000; w1 += 97) {
            for (int w2 = 100; w1 + w2 < 9_900; w2 += 89) {
                int w3 = 10_000 - w1 - w2;
                for (int s1 = 0; s1 <= 3; s1++) {
                    for (int s2 = 0; s2 <= 7; s2++) {
                        for (int s3 = 0; s3 <= 9; s3++) {
                            // percent = (w1*s1/3 + w2*s2/7 + w3*s3/9) / 100, over a common denominator
                            // common denominator 189 = 3*7*9, so each term is scaled to /189
                            BigInteger num = BigInteger.valueOf(w1 * s1 * 63L + w2 * s2 * 27L + w3 * s3 * 21L);
                            BigInteger den = BigInteger.valueOf(189L * 100L);
                            BigInteger[] qr = num.multiply(BigInteger.TEN).divideAndRemainder(den);
                            if (!qr[1].multiply(BigInteger.TWO).equals(den)) {
                                continue; // not an exact tie
                            }
                            ties++;
                            Gradebook book = new Gradebook(new BigDecimal("100"));
                            book.addAssessment(new Assessment("A", "x", BigDecimal.valueOf(3), BigDecimal.valueOf(w1, 2)));
                            book.addAssessment(new Assessment("B", "x", BigDecimal.valueOf(7), BigDecimal.valueOf(w2, 2)));
                            book.addAssessment(new Assessment("C", "x", BigDecimal.valueOf(9), BigDecimal.valueOf(w3, 2)));
                            book.addLearner("SYN-001");
                            book.recordScore("SYN-001", "A", BigDecimal.valueOf(s1));
                            book.recordScore("SYN-001", "B", BigDecimal.valueOf(s2));
                            book.recordScore("SYN-001", "C", BigDecimal.valueOf(s3));
                            BigInteger tenths = qr[0].add(BigInteger.ONE);
                            String want = tenths.divide(BigInteger.TEN) + "." + tenths.mod(BigInteger.TEN);
                            assertEquals(want, Fixtures.finalOf(book.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
                        }
                    }
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(ties > 100, "the search should find many exact ties, found " + ties);
    }
}
