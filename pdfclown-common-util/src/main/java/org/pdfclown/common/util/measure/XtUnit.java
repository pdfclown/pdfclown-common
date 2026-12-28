/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (XtUnit.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util.measure;

import static org.pdfclown.common.util.Conditions.requireState;
import static org.pdfclown.common.util.Conditions.requireType;
import static org.pdfclown.common.util.Objects.nonNull;
import static org.pdfclown.common.util.measure.Units.unwrap;
import static org.pdfclown.common.util.measure.Units.wrap;

import java.io.Serial;
import java.util.Map;
import javax.measure.Dimension;
import javax.measure.Prefix;
import javax.measure.Quantity;
import javax.measure.Unit;
import javax.measure.UnitConverter;
import org.jspecify.annotations.Nullable;
import org.pdfclown.common.util.annot.Immutable;
import tech.units.indriya.AbstractUnit;
import tech.units.indriya.quantity.Quantities;

/**
 * Extended {@linkplain Unit measurement unit}.
 * <p>
 * Provides additional functionality on top of {@linkplain AbstractUnit JSR 385's reference
 * implementation}:
 * </p>
 * <ul>
 * <li>{@linkplain #getQuantityType() quantity type} resolution</li>
 * <li>{@linkplain #get(Number) quantity instantiation}</li>
 * <li>quantity value conversion {@linkplain #to(Unit, double) to} and
 * {@linkplain #from(Unit, double) from} this unit (useful when explicit quantity instantiation is
 * unnecessary)</li>
 * </ul>
 *
 * @param <Q>
 *          Quantity type measured by this unit.
 * @author Stefano Chizzolini
 */
@Immutable
public class XtUnit<Q extends Quantity<Q>> extends AbstractUnit<Q> {
  @Serial
  private static final long serialVersionUID = 1L;

  /**
   * Creates a unit based on the given one.
   */
  @SuppressWarnings("unchecked")
  public static <Q extends Quantity<Q>> XtUnit<Q> of(Unit<Q> base) {
    return new XtUnit<Q>(nonNull(requireType(base, AbstractUnit.class)));
  }

  final AbstractUnit<Q> base;

  protected XtUnit(AbstractUnit<Q> base) {
    super(base.getSymbol());

    this.base = base;

    setName(base.getName());
  }

  @Override
  public int compareTo(Unit<Q> that) {
    return base.compareTo(unwrap(that));
  }

  @Override
  public XtUnit<Q> divide(double divisor) {
    return wrap(base.divide(divisor));
  }

  /**
   * @implNote Marked as final to enforce equivalence symmetry.
   */
  @Override
  public final boolean equals(@Nullable Object o) {
    return this == o || (o instanceof XtUnit<?> that
        && this.base.equals(that.base));
  }

  /**
   * Converts a value from the given unit to this one.
   *
   * @param source
   *          Source unit.
   * @param sourceValue
   *          Value expressed in {@code source} unit.
   * @return Value expressed in this unit.
   */
  public double from(Unit<Q> source, double sourceValue) {
    return source.getConverterTo(base).convert(sourceValue);
  }

  /**
   * Creates the quantity corresponding to a value in this unit.
   */
  public Quantity<Q> get(Number value) {
    return Quantities.getQuantity(value, this);
  }

  @Override
  public Map<? extends Unit<?>, Integer> getBaseUnits() {
    return base.getBaseUnits();
  }

  @Override
  public Dimension getDimension() {
    return base.getDimension();
  }

  /**
   * Quantity type measured by this unit.
   */
  public Class<Q> getQuantityType() {
    return requireState(Units.getQuantityType(this));
  }

  @Override
  public String getSymbol() {
    /*
     * NOTE: In case `base` is `ProductUnit`, the symbol is undefined, so we have to derive it from
     * its string representation (see also `tech.units.indriya.format.SimpleUnitFormat`).
     */
    return super.getSymbol() != null ? super.getSymbol() : base.toString();
  }

  @Override
  public UnitConverter getSystemConverter() {
    return base.getSystemConverter();
  }

  /**
   * @implNote Marked as final to enforce equivalence symmetry.
   */
  @Override
  public final int hashCode() {
    return base.hashCode();
  }

  @Override
  public boolean isEquivalentTo(Unit<Q> that) {
    return base.isEquivalentTo(unwrap(that));
  }

  @Override
  public boolean isSystemUnit() {
    return base.isSystemUnit();
  }

  @Override
  public XtUnit<Q> multiply(double multiplier) {
    return wrap(base.multiply(multiplier));
  }

  @Override
  public Unit<?> pow(int n) {
    return base.pow(n);
  }

  @Override
  public XtUnit<Q> prefix(Prefix prefix) {
    return wrap(base.prefix(prefix));
  }

  @Override
  public XtUnit<Q> shift(double offset) {
    return wrap(base.shift(offset));
  }

  /**
   * Converts a value from this unit to the given one.
   *
   * @param target
   *          Target unit.
   * @param sourceValue
   *          Value expressed in this unit.
   * @return Value expressed in {@code target} unit.
   */
  public double to(Unit<Q> target, double sourceValue) {
    return base.getConverterTo(target).convert(sourceValue);
  }

  @Override
  public String toString() {
    /*
     * NOTE: We cannot rely on the default implementation, as
     * `tech.units.indriya.format.SimpleUnitFormat` expects its own `AbstractUnit` subtypes to
     * resolve the associated symbol.
     */
    return getSymbol();
  }

  @Override
  protected Unit<Q> toSystemUnit() {
    return base.getSystemUnit();
  }
}
