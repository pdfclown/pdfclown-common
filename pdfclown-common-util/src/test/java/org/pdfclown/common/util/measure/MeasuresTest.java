/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (MeasuresTest.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util.measure;

import static javax.measure.MetricPrefix.KILO;
import static javax.measure.MetricPrefix.MILLI;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pdfclown.common.util.measure.Units.HOUR;
import static org.pdfclown.common.util.measure.Units.KILOMETRE;
import static org.pdfclown.common.util.measure.Units.METRE;
import static org.pdfclown.common.util.measure.Units.MINUTE;
import static org.pdfclown.common.util.measure.Units.NUMBER;
import static org.pdfclown.common.util.measure.Units.PERCENT;
import static org.pdfclown.common.util.measure.Units.RADIAN;
import static org.pdfclown.common.util.measure.Units.SECOND;

import javax.measure.Quantity;
import javax.measure.Unit;
import javax.measure.quantity.Mass;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.pdfclown.common.util.__test.BaseTest;
import tech.units.indriya.quantity.Quantities;

/**
 * @author Stefano Chizzolini
 */
class MeasuresTest extends BaseTest {
  /**
   * {@link Measures#within(Quantity, Quantity, Measures.WithinOption...)} tests.
   */
  @Nested
  @DisplayName("within()")
  class Within {
    @Nested
    @DisplayName("absolute value")
    class Absolute {
      @ParameterizedTest(name = "{0}s within 60s = {2}s (negative offset: {1})")
      @CsvSource({
          "0, false, 0",
          "60, false, 60",
          // Clamped.
          "61, false, 60",
          "1e9, false, 60",
          "-1, false, 0",
          "-1e9, false, 0",
          // Negative offset.
          "0, true, 0",
          "60, true, 60",
          "61, true, 60",
          "1e9, true, 60",
          "-1, true, 59",
          "-1e9, true, 0"
      })
      void clamped(double seconds, boolean negativeOffset, double expectedSeconds) {
        Measures.WithinOption[] options = negativeOffset
            ? new Measures.WithinOption[] { Measures.WithinOption.NEGATIVE_OFFSET }
            : new Measures.WithinOption[0];

        assertResult(expectedSeconds, SECOND,
            Measures.within(SECOND.get(seconds), SECOND.get(60), options));
      }

      @Test
      void clampedAfterConversion() {
        // 10 min > 3 min (mixing equivalent indriya and pdfclown units).
        assertResult(3, tech.units.indriya.unit.Units.MINUTE,
            Measures.within(Quantities.getQuantity(10, tech.units.indriya.unit.Units.MINUTE),
                MINUTE.get(3)));

        // 1 h > 3 min, expressed in a different unit (mixing equivalent indriya and pdfclown units).
        assertResult(3, MINUTE, Measures.within(HOUR.get(1),
            Quantities.getQuantity(3, tech.units.indriya.unit.Units.MINUTE)));

        // Negative after conversion.
        assertResult(0, MINUTE, Measures.within(SECOND.get(-5), MINUTE.get(3)));
      }

      @Test
      void convertedToMaxUnit() {
        // 45 s -> 0.75 min.
        assertResult(0.75, MINUTE, Measures.within(SECOND.get(45), MINUTE.get(3)));
        // 500 m -> 0.5 km (mixing equivalent indriya and pdfclown units).
        assertResult(0.5, KILO(tech.units.indriya.unit.Units.METRE),
            Measures.within(METRE.get(500), KILOMETRE.get(2)));
        // 1500 ms -> 1.5 s (mixing equivalent indriya and pdfclown units).
        assertResult(1.5, SECOND, Measures.within(
            Quantities.getQuantity(1500, MILLI(tech.units.indriya.unit.Units.SECOND)),
            SECOND.get(10)));
      }

      @Test
      void equalToMaxInDifferentUnit() {
        // 0.1 h == 6 min: rounding noise MUST NOT push the result beyond max.
        Quantity<?> result = Measures.within(HOUR.get(.1), MINUTE.get(6));

        assertEquals(6, result.getValue().doubleValue(), DELTA);
        assertTrue(result.getValue().doubleValue() <= 6d, "Result MUST NOT exceed max");
      }

      @Test
      void sameUnit() {
        assertResult(30, SECOND, Measures.within(SECOND.get(30), SECOND.get(60)));
      }

      @Test
      void zeroMax() {
        assertResult(0, SECOND, Measures.within(SECOND.get(10), SECOND.get(0)));
      }
    }

    /**
     * Angle is dimensionless in SI terms, but it MUST be told apart from {@code Dimensionless} by
     * quantity type.
     */
    @Nested
    @DisplayName("non-pure dimensionless value (angle case)")
    class Angle {
      @Test
      void absoluteAngle() {
        assertResult(1, RADIAN, Measures.within(RADIAN.get(1), RADIAN.get(Math.PI)));
        assertResult(Math.PI, RADIAN, Measures.within(RADIAN.get(10), RADIAN.get(Math.PI)));
      }

      @Test
      void angleIsNotAFraction() {
        // 1.5 rad MUST NOT be mistaken for a ratio of a time total.
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(RADIAN.get(1.5), SECOND.get(10)));
      }

      @Test
      void derivedAngleUnit() {
        // 0.5 turn (2π rad) = π rad.
        assertResult(Math.PI, RADIAN,
            Measures.within(RADIAN.multiply(2 * Math.PI).get(0.5), RADIAN.get(2 * Math.PI)));
      }

      @Test
      void fractionOfAngle() {
        assertResult(Math.PI / 2, RADIAN,
            Measures.within(PERCENT.get(25), RADIAN.get(2 * Math.PI)));
      }
    }

    @Nested
    @DisplayName("fractional value")
    class Fractional {
      @Test
      void derivedDimensionlessUnit() {
        // 500 per mille = 0.5.
        assertResult(5, SECOND, Measures.within(NUMBER.divide(1000).get(500), SECOND.get(10)));
      }

      @Test
      void integerValues() {
        assertResult(1.5, MINUTE, Measures.within(PERCENT.get(50), MINUTE.get(3)));
      }

      /** Percentage against a time total of 3 minutes. */
      @ParameterizedTest(name = "{0}% of 3min = {2}min (negative offset: {1})")
      @CsvSource({
          "0, false, 0",
          "25, false, 0.75",
          "50, false, 1.5",
          "100, false, 3",
          // Clamped.
          "150, false, 3",
          "10000, false, 3",
          "-10, false, 0",
          "-0.0001, false, 0",
          // Negative offset.
          "0, true, 0",
          "25, true, 0.75",
          "50, true, 1.5",
          "100, true, 3",
          "150, true, 3",
          "10000, true, 3",
          "-10, true, 2.7",
          "-0.0001, true, 2.999997"
      })
      void percentage(double percent, boolean negativeOffset, double expectedMinutes) {
        Measures.WithinOption[] options = negativeOffset
            ? new Measures.WithinOption[] { Measures.WithinOption.NEGATIVE_OFFSET }
            : new Measures.WithinOption[0];

        assertResult(expectedMinutes, MINUTE,
            Measures.within(PERCENT.get(percent), MINUTE.get(3), options));
      }

      /** Plain ratio (identity unit) against a mass total. */
      @ParameterizedTest(name = "ratio {0} of 80kg = {1}kg")
      @CsvSource({
          "0, 0",
          "0.5, 40",
          "1, 80",
          "2, 80",
          "-1, 0"
      })
      void ratio(double ratio, double expectedKg) {
        assertResult(expectedKg, KG, Measures.within(NUMBER.get(ratio), KG.get(80)));
      }

      @Test
      void zeroMax() {
        assertResult(0, SECOND, Measures.within(PERCENT.get(50), SECOND.get(0)));
      }
    }

    @Nested
    @DisplayName("exceptions")
    class IllegalArguments {
      @Test
      void maxNegative() {
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(PERCENT.get(50), SECOND.get(-1)));
      }

      @Test
      void maxPercentage() {
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(PERCENT.get(50), PERCENT.get(100)));
      }

      @Test
      void maxRatio() {
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(NUMBER.get(.5), NUMBER.get(1)));
      }

      @Test
      void valueNan() {
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(SECOND.get(Double.NaN), SECOND.get(10)));
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(PERCENT.get(Double.NaN), SECOND.get(10)));
      }

      @Test
      void valueOfDifferentType() {
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(METRE.get(1), SECOND.get(10)));
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(KG.get(1), METRE.get(10)));
        assertThrows(IllegalArgumentException.class,
            () -> Measures.within(SECOND.get(1), RADIAN.get(10)));
      }
    }

    private static final double DELTA = 1e-9;

    private static final XtUnit<Mass> KG = XtUnit.of(tech.units.indriya.unit.Units.KILOGRAM);

    /**
     * Asserts that {@code actual} is expressed in {@code expectedUnit} (the unit of {@code max})
     * and has the {@code expected} value.
     */
    private static <Q extends Quantity<Q>> void assertResult(double expected, Unit<Q> expectedUnit,
        Quantity<Q> actual) {
      assertThat(expectedUnit.isEquivalentTo(actual.getUnit()), is(true));
      assertEquals(expected, actual.getValue().doubleValue(), DELTA);
    }
  }
}