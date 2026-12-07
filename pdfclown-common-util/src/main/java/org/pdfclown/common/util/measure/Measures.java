/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (Measures.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util.measure;

import static java.lang.Math.max;
import static java.lang.Math.min;
import static org.pdfclown.common.util.Conditions.requireAtLeast;
import static org.pdfclown.common.util.Exceptions.wrongArg;
import static org.pdfclown.common.util.measure.Units.NUMBER;

import javax.measure.Quantity;
import javax.measure.quantity.Dimensionless;
import org.pdfclown.common.util.Enums;
import tech.units.indriya.quantity.Quantities;

/**
 * Measurement utilities.
 *
 * @author Stefano Chizzolini
 */
public final class Measures {
  /**
   * Option for {@link #within(Quantity, Quantity, WithinOption...)}.
   *
   * @author Stefano Chizzolini
   */
  public enum WithinOption {
    /**
     * Treats negative quantities as offset from the upper limit backwards, rather than from the
     * lower limit forwards.
     */
    NEGATIVE_OFFSET
  }

  /**
   * Resolves a quantity against the given limit.
   *
   * @param value
   *          Either a dimensionless quantity representing a fractional value (ratio, percentage,
   *          etc.) to resolve against {@code max}, or a quantity of the same type as {@code max}.
   * @param max
   *          Limit.
   * @return Resolved quantity, clamped to {@code [0, max]} interval.
   */
  public static <Q extends Quantity<Q>> Quantity<Q> within(Quantity<?> value, Quantity<Q> max,
      WithinOption... options) {
    var optionSet = Enums.enumSet(WithinOption.class, options);

    Class<Q> targetType = Units.getQuantityType(max.getUnit());
    if (targetType == null)
      throw wrongArg("max", max, "Quantity type UNKNOWN");
    else if (targetType == Dimensionless.class)
      throw wrongArg("max", max, "Quantity type MUST be dimensional");

    double maxValue = requireAtLeast(max.getValue().doubleValue(), 0d, "max");

    double valueValue;
    {
      Class<?> valueType = Units.getQuantityType(value.getUnit());
      // Fraction?
      if (valueType == Dimensionless.class) {
        valueValue = value.asType(Dimensionless.class).to(NUMBER)
            .getValue().doubleValue() * maxValue;
      }
      // Absolute.
      else if (valueType == targetType) {
        valueValue = value.asType(targetType).to(max.getUnit())
            .getValue().doubleValue();
      } else
        throw wrongArg("value", value, "MUST be dimensionless or {}", targetType);

      if (Double.isNaN(valueValue))
        throw wrongArg("value", value);
      else if (valueValue < 0 && optionSet.contains(WithinOption.NEGATIVE_OFFSET)) {
        valueValue += maxValue;
      }
    }

    // Clamp to [0, max]!
    return Quantities.getQuantity(min(max(valueValue, 0), maxValue), max.getUnit());
  }

  private Measures() {
  }
}
