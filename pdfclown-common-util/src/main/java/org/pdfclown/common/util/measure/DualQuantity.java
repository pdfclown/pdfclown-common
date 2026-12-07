/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (DualQuantity.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util.measure;

import javax.measure.Quantity;
import javax.measure.quantity.Dimensionless;

/**
 * Quantity that can be expressed as either an absolute or a relative value.
 *
 * @param <Q>
 *          Quantity type.
 * @apiNote Useful to provide a unified expression that can be resolved against a limit, such as an
 *          arbitrary position within the duration of a media clip.
 * @author Stefano Chizzolini
 */
public class DualQuantity<Q extends Quantity<Q>> {
  /**
   * Creates an absolute quantity.
   */
  public static <Q extends Quantity<Q>> DualQuantity<Q> abs(Quantity<Q> value) {
    return new DualQuantity<>(value);
  }

  /**
   * Creates a relative quantity (such as a percentage, a fractional number, etc.).
   */
  public static <Q extends Quantity<Q>> DualQuantity<Q> rel(Quantity<Dimensionless> fraction) {
    return new DualQuantity<>(fraction);
  }

  private final Quantity<?> value;

  protected DualQuantity(Quantity<?> value) {
    this.value = value;
  }

  /**
   * Raw quantity.
   */
  public Quantity<?> getRaw() {
    return value;
  }

  /**
   * Resolves this quantity against the given limit.
   *
   * @return Resolved quantity, clamped to {@code [0, max]} interval.
   */
  public Quantity<Q> resolve(Quantity<Q> max, Measures.WithinOption... options) {
    return Measures.within(value, max, options);
  }
}
