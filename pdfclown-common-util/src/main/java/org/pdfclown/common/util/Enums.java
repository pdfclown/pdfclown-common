/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (Enums.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util;

import static java.util.Objects.requireNonNull;
import static org.pdfclown.common.util.Exceptions.wrongArg;
import static org.pdfclown.common.util.Objects.nonNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Enum utilities.
 * <p>
 * This implementation covers multiple enumeration flavors:
 * </p>
 * <ul>
 * <li>{@linkplain Enum regular enumerations}</li>
 * <li>{@linkplain XtEnum domain-bound enumerations}</li>
 * <li>{@linkplain Xnum augmented enumerations}</li>
 * </ul>
 *
 * @implNote The lookups are optimized through caching; consequently, {@link #map(Class)} returns
 *           the same map used on {@link #get(Class, Object)} and {@link #tryGet(Class, Object)}
 *           calls for a given enum type.
 * @author Stefano Chizzolini
 */
public final class Enums {
  private static final Map<Class<?>, Map<?, ?>> values = new HashMap<>();

  /**
   * Converts the given constants to the corresponding set.
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static <E extends Enum<E>> EnumSet<E> enumSet(Class<E> type, E... values) {
    var ret = EnumSet.noneOf(type);
    Collections.addAll(ret, values);
    return ret;
  }

  /**
   * Gets the constant matching the code.
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Code type.
   * @param type
   *          Enum type.
   * @param code
   *          Code to match.
   * @param matcher
   *          Constant-vs-code matcher.
   * @throws IllegalArgumentException
   *           if there is no constant matching {@code code}.
   */
  public static <E, K> E get(Class<E> type, @Nullable K code, BiPredicate<E, K> matcher) {
    E ret = tryGet(type, code, matcher);
    if (ret == null)
      throw wrongArg("code", code, "No matching constant in {}", type);

    return ret;
  }

  /**
   * Gets the constant matching the code.
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Code type.
   * @param type
   *          Enum type.
   * @param code
   *          Code to match.
   * @param mapper
   *          Constant-to-code mapper.
   * @throws IllegalArgumentException
   *           if there is no constant matching {@code code}.
   */
  public static <E, K> E get(Class<E> type, @Nullable K code, Function<E, K> mapper) {
    E ret = tryGet(type, code, mapper);
    if (ret == null)
      throw wrongArg("code", code, "No matching constant in {}", type);

    return ret;
  }

  /**
   * Gets the constant matching the key or fails if missing.
   *
   * @param <E>
   *          Constant type.
   * @param type
   *          Enum type.
   * @param key
   *          Key to match ({@link Enum#name() name} for {@link Enum}, {@link XtEnum#getCode() code}
   *          for {@link XtEnum}).
   * @throws IllegalArgumentException
   *           if there is no constant matching {@code key}.
   */
  public static <E> E get(Class<E> type, @Nullable Object key) {
    E value = tryGet(type, key);
    if (value == null)
      throw wrongArg("key", key, "No matching constant in {}", type);

    return value;
  }

  /**
   * Maps the enumeration type to its default key definition ({@link Enum#name() name} for
   * {@link Enum}, {@link XtEnum#getCode() code} for {@link XtEnum}).
   * <p>
   * {@link Xnum}-derived types are mapped to their closest enumeration (that is, augmented
   * enumeration only in case of interfaces, otherwise their own enumeration). For example, let's
   * say that {@code MyXnum} is an interface extending {@code Xnum}, whilst {@code MyEnum1} and
   * {@code MyEnum2} are enumerations implementing {@code MyXnum}: if {@code type} is
   * {@code MyXnum}, its augmented enumeration is retrieved as-is; on the contrary, if {@code type}
   * is {@code MyEnum1} or {@code MyEnum2}, only their respective enumeration is retrieved.
   * </p>
   * <p>
   * Because of caching, this method is idempotent.
   * </p>
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Key type.
   * @param type
   *          An {@link Enum}-derived implementation or an {@link Xnum}-derived interface.
   * @throws IllegalArgumentException
   *           if {@code type} is neither {@link Enum}- nor {@link Xnum}-derived.
   * @see #get(Class, Object)
   */
  @SuppressWarnings("unchecked")
  public static <E, K> Map<K, E> map(Class<E> type) {
    Map<K, E> typeValues = (Map<K, E>) values.get(type);
    if (typeValues == null) {
      // Augmented enumeration?
      if (Xnum.class.isAssignableFrom(type) && type.isInterface()) {
        values.put(type, typeValues = (Map<K, E>) requireNonNull(
            BaseXnum.get((Class<Xnum<K>>) type)).getConstants());
      } else if (type.isEnum()) {
        /*
         * TODO: make returned map unmodifiable
         */
        /*
         * NOTE: Map reference is immediately mapped into `values` composite map to ensure
         * possibly-concurrent enum loading doesn't interfere with this mapping (an early bug was
         * caused by a call to get(Class<E> type, T key) where the implementation of `type`
         * allocated the map as a static field, like this:
         *
         * private static final Map<String, CssProperty> VALUES = Enums.map(CssProperty.class);
         *
         * The Enums.map(Class<E> type) call reentered here while the map reference hadn't been
         * mapped yet. This fix decouples map building from associated enum loading.
         */
        values.put(type, typeValues = new HashMap<>());

        final Map<K, E> target = typeValues;
        final Function<E, K> keyMapper = XtEnum.class.isAssignableFrom(type)
            ? $ -> (K) ((XtEnum<?>) $).getCode()
            : $ -> (K) ((Enum<?>) $).name();
        map(type, Collector.of(() -> target,
            ($map, $element) -> $map.put(keyMapper.apply($element), $element),
            ($1, $2) -> $1 /* NOP: Map combination makes no sense here */));
      } else
        throw wrongArg("type", type, "MUST be an Enum-derived implementation "
            + "or an Xnum-derived interface");
    }
    return typeValues;
  }

  /**
   * Maps the enumeration type to a custom key definition.
   * <p>
   * NOTE: The returned map is NEVER cached; <i>if your key definition is default, call
   * {@link #map(Class)} instead</i>, so you can leverage caching.
   * </p>
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Key type.
   * @param type
   *          An {@link Enum}-derived implementation or an {@link Xnum}-derived interface.
   * @param keyMapper
   *          Custom key definition.
   * @throws IllegalArgumentException
   *           if {@code type} is neither {@link Enum}- nor {@link Xnum}-derived.
   */
  public static <E, K> Map<K, E> map(Class<E> type, Function<? super E, ? extends K> keyMapper) {
    return map(type, Collectors.toMap(keyMapper, Function.identity()));
  }

  /**
   * Gets the constant matching the code.
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Code type.
   * @param type
   *          Enum type.
   * @param code
   *          Code to match.
   * @param matcher
   *          Constant-vs-code matcher.
   * @return {@code null}, if no match was found.
   */
  public static <E, K> @Nullable E tryGet(Class<E> type, @Nullable K code,
      BiPredicate<E, K> matcher) {
    if (code == null)
      return null;

    for (E value : map(type).values()) {
      if (matcher.test(value, code))
        return value;
    }
    return null;
  }

  /**
   * Gets the constant matching the code.
   *
   * @param <E>
   *          Constant type.
   * @param <K>
   *          Code type.
   * @param type
   *          Enum type.
   * @param code
   *          Code to match.
   * @param mapper
   *          Constant-to-code mapper.
   * @return {@code null}, if no match was found.
   */
  public static <E, K> @Nullable E tryGet(Class<E> type, @Nullable K code, Function<E, K> mapper) {
    return tryGet(type, code, ($constant, $code) -> Objects.equals($code, mapper.apply($constant)));
  }

  /**
   * Gets the constant matching the key.
   *
   * @param <E>
   *          Constant type.
   * @param type
   *          Enum type.
   * @param key
   *          Key to match ({@link Enum#name() name} for {@link Enum}, {@link XtEnum#getCode() code}
   *          for {@link XtEnum}).
   * @return {@code null}, if no match was found.
   */
  @SuppressWarnings("unchecked")
  public static <E> @Nullable E tryGet(Class<E> type, @Nullable Object key) {
    var typeValues = values.get(type);
    return (E) (typeValues != null ? typeValues : map(type)).get(key);
  }

  @SuppressWarnings("unchecked")
  private static <E, K> Map<K, E> map(Class<E> type, Collector<E, ?, Map<K, E>> collector) {
    Stream<E> stream;
    if (Xnum.class.isAssignableFrom(type) && type.isInterface()) {
      stream = (Stream<E>) nonNull(BaseXnum.values((Class<Xnum<K>>) type)).stream();
    } else if (type.isEnum()) {
      stream = Stream.of(type.getEnumConstants());
    } else
      throw wrongArg("type", type, "MUST be an Enum-derived implementation "
          + "or an Xnum-derived interface");

    return stream.collect(collector);
  }

  private Enums() {
  }
}
