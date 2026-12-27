/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (Objects.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util;

import static java.util.Objects.requireNonNull;
import static java.util.Objects.requireNonNullElse;
import static java.util.stream.Collectors.joining;
import static org.apache.commons.lang3.StringUtils.stripToEmpty;
import static org.pdfclown.common.util.Booleans.parseBoolean;
import static org.pdfclown.common.util.Chars.BACKSLASH;
import static org.pdfclown.common.util.Chars.COMMA;
import static org.pdfclown.common.util.Chars.CURLY_BRACE_CLOSE;
import static org.pdfclown.common.util.Chars.CURLY_BRACE_OPEN;
import static org.pdfclown.common.util.Chars.DOLLAR;
import static org.pdfclown.common.util.Chars.DOT;
import static org.pdfclown.common.util.Chars.DQUOTE;
import static org.pdfclown.common.util.Chars.EQUAL;
import static org.pdfclown.common.util.Chars.ROUND_BRACKET_OPEN;
import static org.pdfclown.common.util.Chars.SPACE;
import static org.pdfclown.common.util.Chars.SQUARE_BRACKET_CLOSE;
import static org.pdfclown.common.util.Chars.SQUARE_BRACKET_OPEN;
import static org.pdfclown.common.util.Chars.SQUOTE;
import static org.pdfclown.common.util.Conditions.requireNonNullElseThrow;
import static org.pdfclown.common.util.Exceptions.missing;
import static org.pdfclown.common.util.Exceptions.runtime;
import static org.pdfclown.common.util.Exceptions.wrongArg;
import static org.pdfclown.common.util.Numbers.parseNumber;
import static org.pdfclown.common.util.Strings.EMPTY;
import static org.pdfclown.common.util.Strings.NULL;
import static org.pdfclown.common.util.Strings.S;
import static org.pdfclown.common.util.Strings.lastIndexOfAny;
import static org.pdfclown.common.util.Strings.lastIndexOfElse;
import static org.pdfclown.common.util.collect.Comparators.hierarchicalType;
import static org.pdfclown.common.util.function.Functions.ifPresentTry;
import static org.pdfclown.common.util.function.Functions.to;
import static org.pdfclown.common.util.function.Functions.toElse;
import static org.pdfclown.common.util.function.Functions.toOrNull;
import static org.pdfclown.common.util.reflect.Reflects.stackFrame;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.FieldAccessor;
import net.bytebuddy.implementation.InvocationHandlerAdapter;
import net.bytebuddy.implementation.MethodCall;
import net.bytebuddy.matcher.ElementMatchers;
import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.commons.text.translate.AggregateTranslator;
import org.apache.commons.text.translate.CharSequenceTranslator;
import org.apache.commons.text.translate.EntityArrays;
import org.apache.commons.text.translate.JavaUnicodeEscaper;
import org.apache.commons.text.translate.LookupTranslator;
import org.apache.commons.text.translate.OctalUnescaper;
import org.jspecify.annotations.Nullable;
import org.pdfclown.common.util.annot.PolyNull;
import org.pdfclown.common.util.collect.Comparators;
import org.pdfclown.common.util.collect.Comparators.HierarchicalTypeComparator;
import org.pdfclown.common.util.io.ResourceNames;
import org.pdfclown.common.util.regex.Patterns;
import org.pdfclown.common.util.stream.Streams;

/**
 * Object utilities.
 * <h4>Features</h4>
 * <ul>
 * <li>object representation in string form:
 * <ul>
 * <li>{@link #toQualifiedString(Object) toQualifiedString}</li>
 * <li>{@link #toSqnQualifiedString(Object) toSqnQualifiedString}</li>
 * <li>{@link #toStableString(Object) toStableString}</li>
 * <li>{@link #toStringWithProperties(Object, String, Object) toStringWithProperties}</li>
 * <li>{@link #toStringWithValues(Object, Object) toStringWithValues}</li>
 * </ul>
 * </li>
 * <li>object representation in literal form:
 * <ul>
 * <li>{@link #basicLiteral(Object) basicLiteral}</li>
 * <li>{@link #deepLiteral(Object) deepLiteral}</li>
 * <li>{@link #literal(Object) literal}</li>
 * <li>{@link #parseLiteral(String) parseLiteral}</li>
 * <li>{@link #stableLiteral(Object) stableLiteral}</li>
 * <li>{@link #textLiteral(Object) textLiteral}</li>
 * </ul>
 * </li>
 * <li>object handling:
 * <ul>
 * <li>{@link #clone(Cloneable) clone}</li>
 * <li>{@link #closeQuietly(AutoCloseable) closeQuietly}</li>
 * <li>{@link #tryCast(Object, Class) tryCast}</li>
 * <li>{@link #xcast(Object) xcast}</li>
 * <li>{@link #xflat(Object) xflat}</li>
 * <li>{@link #xinstanceof(Object, Class) xinstanceof}</li>
 * </ul>
 * </li>
 * <li>object comparison:
 * <ul>
 * <li>{@link #anyThat(Object, BiPredicate, Object) anyThat}</li>
 * <li>{@link #deepEquals(Object, Object, Class, Function, boolean) deepEquals}</li>
 * <li>{@link #deepEqualsRef(Object, Object, Class, Function, boolean) deepEqualsRef}</li>
 * <li>{@link #equalsAny(Object, Object, Object) equalsAny}</li>
 * <li>{@link #isSame(Object, Object) isSame}</li>
 * </ul>
 * </li>
 * <li>object nullness:
 * <ul>
 * <li>{@link #elseGetOrNull(Object, Supplier) elseGetOrNull}</li>
 * <li>{@link #nonNull(Object) nonNull}</li>
 * <li>{@link #opt(Object) opt}</li>
 * </ul>
 * </li>
 * <li>resource resolution:
 * <ul>
 * <li>{@link #findResource(String, Object) findResource}</li>
 * <li>{@link #findResourceStream(String, Object) findResourceStream}</li>
 * <li>{@link #resource(String, Object) resource}</li>
 * <li>{@link #resourceStream(String, Object) resourceStream}</li>
 * </ul>
 * </li>
 * <li>type representation in string form:
 * <ul>
 * <li>{@link #fqn(Object) fqn}</li>
 * <li>{@link #fqnd(Object) fqnd}</li>
 * <li>{@link #pkg(Object) pkg}</li>
 * <li>{@link #sfqn(Object) sfqn}</li>
 * <li>{@link #sfqnd(Object) sfqnd}</li>
 * <li>{@link #simpleName(Object) simpleName}</li>
 * <li>{@link #sqn(Object) sqn}</li>
 * <li>{@link #sqnd(Object) sqnd}</li>
 * </ul>
 * </li>
 * <li>type resolution:
 * <ul>
 * <li>{@link #asType(Object) asType}</li>
 * <li>{@link #asTopLevelType(Object) asTopLevelType}</li>
 * <li>{@link #enclosingTypes(Class, boolean)}</li>
 * <li>{@link #init(Class) init}</li>
 * <li>{@link #isBasic(Object) isBasic}</li>
 * <li>{@link #isSameType(Object, Object) isSameType}</li>
 * <li>{@link #loader(Object) loader}</li>
 * <li>{@link #subTypes(Class, ScanResult) subTypes}</li>
 * <li>{@link #superTypes(Class) superTypes}</li>
 * <li>{@link #tryInit(Class) tryInit}</li>
 * <li>{@link #tryType(String) tryType}</li>
 * <li>{@link #type(Object) type}</li>
 * <li>{@link #types(ClassLoader) types}</li>
 * </ul>
 * </li>
 * <li>miscellaneous:
 * <ul>
 * <li>{@link #found(int) found}</li>
 * </ul>
 * </li>
 * </ul>
 *
 * @author Stefano Chizzolini
 */
public final class Objects {
  /**
   * Thrown to indicate that the code has failed to {@linkplain Objects#xcast(Object, Object)
   * cross-cast} an object.
   * <p>
   * Failure is typically caused by lack of corresponding type in target class loader context.
   * </p>
   */
  public static class ClassXCastException extends ClassCastException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ClassXCastException(String message) {
      this(message, null);
    }

    public ClassXCastException(String message, @Nullable Throwable cause) {
      super(message);

      initCause(cause);
    }
  }

  /**
   * Fully-qualified name.
   *
   * @author Stefano Chizzolini
   */
  public record FQName(String qualifier, String simpleName) {
    /**
     * Creates an {@code FQName} from a raw type name.
     */
    public static FQName of(String typeName) {
      String simpleName = Objects.simpleName(requireNonNull(typeName, "typeName"));
      return simpleName.length() == typeName.length() ? new FQName(EMPTY, typeName)
          : new FQName(typeName.substring(0, typeName.length() - simpleName.length() - 1),
              simpleName);
    }

    @Override
    public String toString() {
      return (!qualifier.isEmpty() ? qualifier + DOT : EMPTY) + simpleName;
    }
  }

  static class ProxySpace {
    /**
     * Proxy instances by source instance.
     */
    final Map<Object, Object> instances = new WeakHashMap<>();
    /**
     * Proxy types by fully-qualified name.
     */
    @SuppressWarnings("rawtypes")
    final Map<String, Class> types = new HashMap<>();
  }

  /**
   * Flag value used to represent the absence of occurrences searched across zero-based sequences.
   * <p>
   * Use {@link #found(int)} to check search results.
   * </p>
   *
   * @see String#indexOf(int)
   * @see String#lastIndexOf(int)
   * @see List#indexOf(Object)
   */
  public static final int INDEX__NOT_FOUND = -1;

  /**
   * Literal string escape filter.
   * <p>
   * Differently from {@link StringEscapeUtils#escapeJava(String)}, this translator doesn't escape
   * Unicode characters.
   * </p>
   *
   * @see #LITERAL_STRING_UNESCAPE
   * @see StringEscapeUtils#ESCAPE_JAVA
   */
  private static final CharSequenceTranslator LITERAL_STRING_ESCAPE = new AggregateTranslator(
      new LookupTranslator(Map.of(
          "\"", "\\\"",
          "\\", "\\\\")),
      new LookupTranslator(EntityArrays.JAVA_CTRL_CHARS_ESCAPE),
      JavaUnicodeEscaper.below(32));

  /**
   * Literal string unescape filter.
   * <p>
   * Differently from {@link StringEscapeUtils#unescapeJava(String)}, this translator doesn't
   * unescape Unicode characters.
   * </p>
   *
   * @see #LITERAL_STRING_ESCAPE
   * @see StringEscapeUtils#UNESCAPE_JAVA
   */
  private static final CharSequenceTranslator LITERAL_STRING_UNESCAPE = new AggregateTranslator(
      new OctalUnescaper(), // .between('\1', '\377'),
      new LookupTranslator(EntityArrays.JAVA_CTRL_CHARS_UNESCAPE),
      new LookupTranslator(Map.of(
          "\\\\", "\\",
          "\\\"", "\"",
          "\\'", "'",
          "\\", EMPTY)));

  private static final Pattern PATTERN__QUALIFIED_TO_STRING =
      Pattern.compile("((?:\\w+[.$])*\\w+)([^\\w.$].*)?");

  private static final Set<Class<?>> BASIC_TYPES = Set.of(
      Boolean.class,
      Byte.class,
      Character.class,
      Double.class,
      Float.class,
      Integer.class,
      Long.class,
      Short.class,
      String.class,
      Void.class);

  private static final Map<ClassLoader, ProxySpace> proxySpaces = new WeakHashMap<>();

  private static final String TO_STRING_CLOSE = S + SQUARE_BRACKET_CLOSE;
  private static final String TO_STRING_OPEN = S + SQUARE_BRACKET_OPEN;
  private static final String TO_STRING_PROPERTY_SEPARATOR = S + EQUAL;
  private static final String TO_STRING_PROPERTY_LIST_SEPARATOR = S + COMMA + SPACE;
  private static final String TO_STRING_VALUE_LIST_SEPARATOR = S + SPACE;

  private static final Pattern PATTERN__TO_STRING_OBJID = Pattern.compile("@[0-9a-fA-F]+$");

  /**
   * Formatter for stable decimal representation.
   * <p>
   * Numbers with up to 5 decimal places are formatted as-is, otherwise in exponential notation with
   * up to 10 digit precision — this way, tiny numbers are represented without being clipped to
   * zero, and any decimal number is represented unambiguously even when clipped (for example,
   * {@code 100.00000000001} is represented as {@code 1E2} instead of {@code 100}).
   * </p>
   */
  private static final ThreadLocal<Function<Number, String>> FORMATTER__STABLE_DECIMAL =
      ThreadLocal.withInitial(() -> {
        var plainFormatter = (DecimalFormat) DecimalFormat.getInstance(Locale.ROOT);
        plainFormatter.applyPattern("#.#####");

        var expFormatter = (DecimalFormat) DecimalFormat.getInstance(Locale.ROOT);
        expFormatter.applyPattern("#.#########E0");

        return $ -> {
          double doubleValue = $.doubleValue();
          // Integer or non-finite floating-point number?
          if (doubleValue == $.intValue()
              || Double.isNaN(doubleValue)
              || Double.isInfinite(doubleValue))
            return String.valueOf($);
          // Finite floating-point number.
          else {
            /*
             * NOTE: The string representation is the most reliable way to calculate the actual
             * decimal places of floating point numbers.
             */
            var v = new BigDecimal(String.valueOf($));
            return (v.scale() > 5 ? expFormatter : plainFormatter).format(v);
          }
        };
      });

  /**
   * Gets whether an object matches the other one according to the predicate.
   *
   * @implNote This method is redundant; it's intended as a convenience for complex multi-case
   *           conditional statements, to even out the predicate representation across the cases.
   */
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other) {
    return predicate.test(obj, other);
  }

  /**
   * Gets whether an object matches any of the others according to the predicate.
   */
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other1, U other2) {
    return predicate.test(obj, other1)
        || predicate.test(obj, other2);
  }

  /**
   * Gets whether an object matches any of the others according to the predicate.
   */
  @SafeVarargs
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other1, U... others) {
    /*
     * NOTE: Because of the limited expressiveness of varargs, in order to force the callers to
     * specify enough arguments, we have to declare additional parameters (`other1`) in the
     * signature; this way, the static call resolution hits the other overloads unless exceeding
     * arguments cause it to fall back to this one -- despite its inherent ugliness, this is the
     * standard way Java API itself deals with such case.
     */

    if (predicate.test(obj, other1))
      return true;

    for (var other : others) {
      if (predicate.test(obj, other))
        return true;
    }
    return false;
  }

  /**
   * Gets whether an object matches any of the others according to the predicate.
   */
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other1, U other2, U other3) {
    return predicate.test(obj, other1)
        || predicate.test(obj, other2)
        || predicate.test(obj, other3);
  }

  /**
   * Gets whether an object matches any of the others according to the predicate.
   */
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other1, U other2, U other3, U other4) {
    return predicate.test(obj, other1)
        || predicate.test(obj, other2)
        || predicate.test(obj, other3)
        || predicate.test(obj, other4);
  }

  /**
   * Gets whether an object matches any of the others according to the predicate.
   */
  public static <T extends @Nullable Object, U extends @Nullable Object> boolean anyThat(T obj,
      BiPredicate<T, U> predicate, U other1, U other2, U other3, U other4, U other5) {
    return predicate.test(obj, other1)
        || predicate.test(obj, other2)
        || predicate.test(obj, other3)
        || predicate.test(obj, other4)
        || predicate.test(obj, other5);
  }

  /**
   * Gets the top-level type corresponding to an object.
   *
   * @see #asType(Object)
   */
  public static @PolyNull @Nullable Class<?> asTopLevelType(@PolyNull @Nullable Object obj) {
    Class<?> type = asType(obj);
    if (type != null) {
      while (type.getEnclosingClass() != null) {
        type = type.getEnclosingClass();
      }
    }
    return type;
  }

  /**
   * Gets the class corresponding to an object.
   * <p>
   * Same as {@link #type(Object)}, unless {@code obj} is {@link Class} (in such case, returns
   * itself).
   * </p>
   *
   * @see #asTopLevelType(Object)
   * @see #type(Object)
   */
  public static @PolyNull @Nullable Class<?> asType(@PolyNull @Nullable Object obj) {
    return obj != null ? (obj instanceof Class<?> c ? c : obj.getClass()) : null;
  }

  /**
   * Maps an object to its literal string representation if primitive, otherwise to its simple
   * string representation.
   *
   * @return Same as {@link #literal(Object)}, except non-basic objects are represented
   *         {@linkplain Object#toString() as-is}.
   * @see #literal(Object)
   * @see #deepLiteral(Object)
   * @see #stableLiteral(Object)
   * @see #textLiteral(Object)
   */
  public static String basicLiteral(@Nullable Object obj) {
    return literal(obj, Object::toString);
  }

  /**
   * Clones an object.
   * <p>
   * Overcomes {@link java.lang.Cloneable}'s original limitation (provided {@code obj} overrides
   * {@link Object#clone()} according to the specification) and ensures also a neat cast.
   * </p>
   */
  @SuppressWarnings("unchecked")
  public static <T extends Cloneable> T clone(T obj) {
    return obj instanceof XtCloneable c ? (T) c.clone()
        : ObjectUtils.clone(obj);
  }

  /**
   * Quietly closes an object.
   */
  public static <T extends AutoCloseable> void closeQuietly(@Nullable T obj) {
    ifPresentTry(obj, AutoCloseable::close);
  }

  /**
   * Gets whether the two resolved elements are equal.
   *
   * @param <R>
   *          Reference (that is, unresolved element) type.
   * @param <T>
   *          Object (that is, resolved element) type.
   * @param o1
   *          Resolved element 1.
   * @param o2
   *          Resolved element 2.
   * @param baseRefType
   *          Base unresolved element type.
   * @param resolver
   *          Element resolver.
   * @param raw
   *          Whether comparison is done on resolved elements only; otherwise, unresolved elements
   *          are required to be of the same type in order to be resolved.
   */
  @SuppressWarnings({ "ReferenceEquality", "unchecked" })
  public static <R, T> boolean deepEquals(@Nullable T o1, @Nullable T o2, Class<R> baseRefType,
      Function<? super R, @Nullable T> resolver, boolean raw) {
    if (o1 == o2)
      return true;
    else if (o1 == null || o2 == null)
      return false;
    else if (o1 instanceof Map && o2 instanceof Map)
      return deepEqualsMap((Map<?, R>) o1, (Map<?, R>) o2, baseRefType, resolver, raw);
    else if (o1 instanceof List && o2 instanceof List)
      return deepEqualsList((List<R>) o1, (List<R>) o2, baseRefType, resolver, raw);
    else if (o1 instanceof Collection && o2 instanceof Collection)
      return deepEqualsCollection((Collection<R>) o1, (Collection<R>) o2, baseRefType, resolver,
          raw);
    else
      return o1.equals(o2);
  }

  /**
   * Gets whether the two unresolved elements are equal.
   *
   * @param <R>
   *          Reference (that is, unresolved element) type.
   * @param <T>
   *          Object (that is, resolved element) type.
   * @param ref1
   *          Unresolved element 1.
   * @param ref2
   *          Unresolved element 2.
   * @param baseRefType
   *          Base unresolved element type.
   * @param resolver
   *          Element resolver.
   * @param raw
   *          Whether comparison is done on resolved elements only; otherwise, unresolved elements
   *          are required to be of the same type in order to be resolved.
   */
  @SuppressWarnings("ReferenceEquality")
  public static <R, T> boolean deepEqualsRef(@Nullable R ref1, @Nullable R ref2,
      Class<R> baseRefType, Function<? super @Nullable R, @Nullable T> resolver, boolean raw) {
    if (ref1 == ref2)
      return true;
    else if (!raw && !isSameType(ref1, ref2))
      return false;

    return deepEquals(resolver.apply(ref1), resolver.apply(ref2), baseRefType, resolver, raw);
  }

  /**
   * Maps an object to its literal string representation if primitive, otherwise to its simple
   * string representation, elements inclusive (in case of array, {@linkplain Collection collection}
   * or {@linkplain Map map}).
   *
   * @return Same as {@link #basicLiteral(Object)}, except in case {@code obj} is an array, a
   *         collection or a map.
   * @see #literal(Object)
   * @see #basicLiteral(Object)
   * @see #stableLiteral(Object)
   * @see #textLiteral(Object)
   */
  public static String deepLiteral(@Nullable Object obj) {
    return deepLiteral(obj, Objects::deepLiteral, Object::toString);
  }

  /**
   * Maps an object to its literal string representation, elements inclusive (in case of array,
   * {@linkplain Collection collection} or {@linkplain Map map}).
   *
   * @param formatter
   *          Formatter applied to elements in arrays, collections or maps. Typically, a recursive
   *          reference to the calling method.
   * @param nonBasicFormatter
   *          Formatter applied to non-basic objects.
   * @return Same as {@link #literal(Object, Function)}, except in case {@code obj} is an array, a
   *         collection or a map.
   * @see #literal(Object)
   * @see #basicLiteral(Object)
   * @see #stableLiteral(Object)
   * @see #textLiteral(Object)
   */
  public static String deepLiteral(@Nullable Object obj,
      Function<@Nullable Object, String> formatter, Function<Object, String> nonBasicFormatter) {
    if (obj instanceof Collection<?> c)
      return c.stream()
          .map(formatter)
          .collect(joining(S + COMMA + SPACE, S + SQUARE_BRACKET_OPEN, S + SQUARE_BRACKET_CLOSE));
    else if (obj instanceof Map<?, ?> m)
      return m.entrySet().stream()
          .map($ -> formatter.apply($.getKey()) + EQUAL + formatter.apply($.getValue()))
          .collect(joining(S + COMMA + SPACE, S + CURLY_BRACE_OPEN, S + CURLY_BRACE_CLOSE));
    else if (obj != null && obj.getClass().isArray())
      return Streams.fromArray(obj)
          .map(formatter)
          .collect(joining(S + COMMA + SPACE, S + SQUARE_BRACKET_OPEN, S + SQUARE_BRACKET_CLOSE));
    else
      return literal(obj, nonBasicFormatter);
  }

  /**
   * Returns the object, if defined, otherwise the supplied default.
   * <p>
   * Contrary to {@link java.util.Objects#requireNonNullElseGet(Object, Supplier)}, this method
   * doesn't enforce its result to be non-null.
   * </p>
   *
   * @param <T>
   *          Object type.
   * @param obj
   *          Object to evaluate.
   * @param defaultSupplier
   *          Object supplier if {@code obj} is undefined.
   * @see java.util.Objects#requireNonNull(Object)
   * @see java.util.Objects#requireNonNullElse(Object, Object)
   * @see java.util.Objects#requireNonNullElseGet(Object, Supplier)
   */
  public static <T> @Nullable T elseGetOrNull(@Nullable T obj,
      Supplier<? extends @Nullable T> defaultSupplier) {
    return obj != null ? obj : defaultSupplier.get();
  }

  /**
   * Gets the types enclosing the given one.
   *
   * @param selfInclusive
   *          Whether {@code type} itself has to be included in the result.
   * @see #subTypes(Class, ScanResult)
   * @see #superTypes(Class)
   */
  @SuppressWarnings("rawtypes")
  public static Stream<Class> enclosingTypes(Class type, boolean selfInclusive) {
    if (type.getEnclosingClass() == null)
      return selfInclusive ? Stream.of(type) : Stream.of();

    var types = new ArrayDeque<Class>();
    do {
      if (selfInclusive) {
        types.push(type);
      } else {
        selfInclusive = true;
      }
      type = type.getEnclosingClass();
    } while (type != null);
    return types.stream();
  }

  /**
   * Gets whether an object matches any of the others.
   */
  public static boolean equalsAny(@Nullable Object obj, @Nullable Object other1,
      @Nullable Object other2) {
    return java.util.Objects.equals(obj, other1)
        || java.util.Objects.equals(obj, other2);
  }

  /**
   * Gets whether an object matches any of the others.
   */
  public static boolean equalsAny(@Nullable Object obj, @Nullable Object other1,
      @Nullable Object other2, @Nullable Object... others) {
    /*
     * NOTE: Because of the limited expressiveness of varargs, in order to force the callers to
     * specify enough arguments, we have to declare additional parameters (`other1`, `other2`) in
     * the signature; this way, the static call resolution hits the other overloads unless exceeding
     * arguments cause it to fall back to this one -- despite its inherent ugliness, this is the
     * standard way Java API itself deals with such case.
     */

    if (java.util.Objects.equals(obj, other1)
        || java.util.Objects.equals(obj, other2))
      return true;

    for (var other : others) {
      if (java.util.Objects.equals(obj, other))
        return true;
    }
    return false;
  }

  /**
   * Gets whether an object matches any of the others.
   */
  public static boolean equalsAny(@Nullable Object obj, @Nullable Object other1,
      @Nullable Object other2, @Nullable Object other3) {
    return java.util.Objects.equals(obj, other1)
        || java.util.Objects.equals(obj, other2)
        || java.util.Objects.equals(obj, other3);
  }

  /**
   * Gets whether an object matches any of the others.
   */
  public static boolean equalsAny(@Nullable Object obj, @Nullable Object other1,
      @Nullable Object other2, @Nullable Object other3, @Nullable Object other4) {
    return java.util.Objects.equals(obj, other1)
        || java.util.Objects.equals(obj, other2)
        || java.util.Objects.equals(obj, other3)
        || java.util.Objects.equals(obj, other4);
  }

  /**
   * Gets whether an object matches any of the others.
   */
  public static boolean equalsAny(@Nullable Object obj, @Nullable Object other1,
      @Nullable Object other2, @Nullable Object other3, @Nullable Object other4,
      @Nullable Object other5) {
    return java.util.Objects.equals(obj, other1)
        || java.util.Objects.equals(obj, other2)
        || java.util.Objects.equals(obj, other3)
        || java.util.Objects.equals(obj, other4)
        || java.util.Objects.equals(obj, other5);
  }

  /**
   * Finds the resource corresponding to a name.
   *
   * @param name
   *          Resource name. Absolute names can be expressed with leading slash even if
   *          {@code classpathContext} is {@link ClassLoader}.
   * @param classpathContext
   *          Object for classpath lookup (either {@link ClassLoader} or an object whose
   *          {@linkplain #asType(Object) corresponding class} is resolved from).
   * @apiNote Useful as a fluent alternative to {@link Class#getResource(String)} and
   *          {@link ClassLoader#getResource(String)}.
   * @see #resource(String, Object)
   */
  public static Optional<URL> findResource(String name, Object classpathContext) {
    return opt(classpathContext instanceof ClassLoader c
        ? c.getResource(ResourceNames.rel(name))
        : requireNonNull(asType(classpathContext), "`classpathContext`").getResource(name));
  }

  /**
   * Finds the resource stream corresponding to a name.
   *
   * @param name
   *          Resource name. Absolute names can be expressed with leading slash even if
   *          {@code classpathContext} is {@link ClassLoader}.
   * @param classpathContext
   *          Object for classpath lookup (either {@link ClassLoader} or an object whose
   *          {@linkplain #asType(Object) corresponding class} is resolved from).
   * @apiNote Useful as a fluent alternative to {@link Class#getResourceAsStream(String)} and
   *          {@link ClassLoader#getResourceAsStream(String)}.
   * @see #resourceStream(String, Object)
   */
  public static Optional<InputStream> findResourceStream(String name, Object classpathContext) {
    return opt(classpathContext instanceof ClassLoader c
        ? c.getResourceAsStream(ResourceNames.rel(name))
        : requireNonNull(asType(classpathContext), "`classpathContext`").getResourceAsStream(name));
  }

  /**
   * Gets whether a zero-based index represents a match.
   *
   * @see String#indexOf(String)
   * @see String#lastIndexOf(String)
   * @see List#indexOf(Object)
   * @see java.util.Collections#binarySearch(List, Object)
   */
  public static boolean found(int index) {
    return index >= 0;
  }

  /**
   * Gets the fully-qualified class name of an object.
   * <p>
   * Corresponds to the {@linkplain Class#getName() class name}, resolved via
   * {@link #asType(Object)}.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @see #fqnd(Object)
   * @see #sfqn(Object)
   * @see #sqn(Object)
   */
  public static String fqn(@Nullable Object obj) {
    return doFqn(obj, false, false);
  }

  /**
   * Gets the dotted fully-qualified class name of an object.
   * <p>
   * The {@linkplain Class#getName() class name}, resolved via {@link #asType(Object)}, has its
   * inner-class binary name separators ($) replaced with dots (for example,
   * {@code org.pdfclown.common.util.Objects$ClassXCastException} returns
   * {@code "org.pdfclown.common.util.Objects.ClassXCastException"}).
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @see #fqn(Object)
   * @see #sfqn(Object)
   * @see #sqnd(Object)
   */
  public static String fqnd(@Nullable Object obj) {
    return doFqn(obj, false, true);
  }

  /**
   * Ensures a class name has inner-class binary name separators ($) replaced with dots.
   * <p>
   * No syntactic check is applied to {@code typeName}.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @see #sfqn(String)
   * @see #sqnd(String)
   */
  public static String fqnd(@Nullable String typeName) {
    return doFqn(typeName, false, true);
  }

  /**
   * Initializes a class.
   * <p>
   * This is the unchecked equivalent of {@link Class#forName(String)}.
   * </p>
   *
   * @param type
   *          Class to initialize.
   * @return {@code type}
   * @throws RuntimeException
   *           if class initialization failed.
   * @see #tryInit(Class)
   */
  public static Class<?> init(Class<?> type) {
    return init(type.getName(), type);
  }

  /**
   * Initializes a class.
   * <p>
   * This is the unchecked equivalent of {@link Class#forName(String)}.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to initialize.
   * @return Initialized class.
   * @throws RuntimeException
   *           if class initialization failed.
   * @see #tryInit(String)
   * @see #type(String)
   */
  public static Class<?> init(String typeName) {
    return init(typeName, null);
  }

  /**
   * Initializes a class.
   * <p>
   * This is the unchecked equivalent of {@link Class#forName(String, boolean, ClassLoader)
   * Class.forName(typeName, true, classLoader)}.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to initialize.
   * @param classpathContext
   *          Object whose {@link ClassLoader} must be used as loading context ({@code null}, to
   *          resolve with the class loader of the current (that is, calling) class).
   * @return Initialized class.
   * @throws RuntimeException
   *           if class initialization failed.
   * @see #tryInit(String, Object)
   * @see #type(String, Object)
   */
  public static Class<?> init(String typeName, @Nullable Object classpathContext) {
    return nonNull(doLoadType(typeName, true, classpathContext, true));
  }

  /**
   * Gets whether a type is basic.{@jada.doc}
   * <p>
   * <b>Basic types</b> comprise primitive wrappers, {@link String} and {@link Void} (null).
   * </p>
   * {@jada.doc END}
   */
  public static boolean isBasic(@Nullable Class<?> type) {
    return BASIC_TYPES.contains(requireNonNullElse(type, Void.class));
  }

  /**
   * Gets whether an object belongs to a basic type.{@jada.reuseDoc}
   * <p>
   * <b>Basic types</b> comprise primitive wrappers, {@link String} and {@link Void} (null).
   * </p>
   * {@jada.reuseDoc END}
   */
  public static boolean isBasic(@Nullable Object obj) {
    return isBasic(type(obj));
  }

  /**
   * Gets whether objects are the same instance, or both null.
   */
  @SuppressWarnings("ReferenceEquality")
  public static boolean isSame(@Nullable Object o1, @Nullable Object o2) {
    return o1 == o2;
  }

  /**
   * Gets whether objects belong to exactly the same type.
   */
  public static boolean isSameType(@Nullable Object o1, @Nullable Object o2) {
    return type(o1) == type(o2);
  }

  /**
   * Maps an object to its literal string representation.
   * <p>
   * The result is syntactically compatible with Java language, so it can be safely used in source
   * code.
   * </p>
   *
   * @return
   *         <ul>
   *         {@jada.reuseDoc :return}
   *         <li>if {@code obj} is undefined: {@value Strings#NULL}</li>
   *         <li>if {@code obj} is {@link Float} or {@link Long}: {@link Object#toString()},
   *         suffixed with literal qualifier (disambiguation against respective default literal
   *         types, {@link Double} or {@link Integer})</li>
   *         <li>if {@code obj} is other {@link Number} or {@link Boolean}:
   *         {@link Object#toString()}</li>
   *         <li>if {@code obj} is {@link Character}: {@link Object#toString()}, escaped and wrapped
   *         with single quotes</li>
   *         <li>if {@code obj} is {@link String}: {@link Object#toString()}, escaped and wrapped
   *         with double quotes</li>
   *         <li>if {@code obj} is {@link Class}: {@linkplain #fqnd(Object) dotted fully-qualified
   *         class name}, or {@linkplain Class#getSimpleName() simple name} for common types (under
   *         {@code java.lang} package)</li>{@jada.reuseDoc END}
   *         <li>otherwise: like {@code String}</li>
   *         </ul>
   * @see #basicLiteral(Object)
   * @see #deepLiteral(Object)
   * @see #stableLiteral(Object)
   * @see #textLiteral(Object)
   * @see #parseLiteral(String)
   */
  public static String literal(@Nullable Object obj) {
    return literal(obj, $ -> literal($.toString()));
  }

  /**
   * Maps an object to its literal string representation.
   *
   * @param nonBasicFormatter
   *          Formatter applied to non-basic objects.
   * @return
   *         <ul>
   *         {@jada.doc return}
   *         <li>if {@code obj} is undefined: {@value Strings#NULL}</li>
   *         <li>if {@code obj} is {@link Float} or {@link Long}: {@link Object#toString()},
   *         suffixed with literal qualifier (disambiguation against respective default literal
   *         types, {@link Double} or {@link Integer})</li>
   *         <li>if {@code obj} is other {@link Number} or {@link Boolean}:
   *         {@link Object#toString()}</li>
   *         <li>if {@code obj} is {@link Character}: {@link Object#toString()}, escaped and wrapped
   *         with single quotes</li>
   *         <li>if {@code obj} is {@link String}: {@link Object#toString()}, escaped and wrapped
   *         with double quotes</li>
   *         <li>if {@code obj} is {@link Class}: {@linkplain #fqnd(Object) dotted fully-qualified
   *         class name}, or {@linkplain Class#getSimpleName() simple name} for common types (under
   *         {@code java.lang} package)</li>{@jada.doc END}
   *         <li>otherwise: applies {@code nonBasicFormatter}</li>
   *         </ul>
   * @see #basicLiteral(Object)
   * @see #textLiteral(Object)
   * @see #parseLiteral(String)
   */
  public static String literal(@Nullable Object obj, Function<Object, String> nonBasicFormatter) {
    if (obj == null)
      return NULL;
    else if (obj instanceof Number) {
      if (obj instanceof Float f) {
        if (Float.isNaN(f))
          return "Float.NaN";
        else if (f == Float.NEGATIVE_INFINITY)
          return "Float.NEGATIVE_INFINITY";
        else if (f == Float.POSITIVE_INFINITY)
          return "Float.POSITIVE_INFINITY";
        else
          return obj + "F" /*
                            * NOTE: Literal float MUST be marked by suffix to override default
                            * double type
                            */;
      } else if (obj instanceof Double d) {
        if (Double.isNaN(d))
          return "Double.NaN";
        else if (d == Double.NEGATIVE_INFINITY)
          return "Double.NEGATIVE_INFINITY";
        else if (d == Double.POSITIVE_INFINITY)
          return "Double.POSITIVE_INFINITY";
        else
          return obj.toString();
      } else if (obj instanceof Long)
        return obj + "L" /*
                          * NOTE: Literal long MUST be marked by suffix to override default integer
                          * type
                          */;
      else
        return obj.toString();
    } else if (obj instanceof Boolean)
      return obj.toString();
    else if (obj instanceof Character c)
      return S + SQUOTE + (c == SQUOTE ? S + BACKSLASH : EMPTY) + obj + SQUOTE;
    else if (obj instanceof String s)
      return S + DQUOTE + LITERAL_STRING_ESCAPE.translate(s) + DQUOTE;
    else if (obj instanceof Class<?> c)
      return to(c, $ -> $.getPackageName().startsWith("java.lang")
          ? $.getSimpleName() /*
                               * NOTE: The names of classes belonging to common packages are
                               * simplified to avoid noise
                               */
          : fqnd($));
    else
      return nonBasicFormatter.apply(obj);
  }

  /**
   * Gets the class loader associated to an object.
   *
   * @param classpathContext
   *          Object whose {@link ClassLoader} must be used as loading context ({@code null}, to
   *          resolve with the class loader of the current (that is, calling) class).
   * @return
   *         <ul>
   *         <li>current class loader (that is, associated to the calling class), if
   *         {@code classpathContext} is {@code null}</li>
   *         <li>{@code classpathContext}, if it is a {@link ClassLoader} itself</li>
   *         <li>class loader of the class {@linkplain #asType(Object) corresponding} to
   *         {@code classpathContext}, otherwise</li>
   *         </ul>
   */
  public static ClassLoader loader(@Nullable Object classpathContext) {
    return classpathContext instanceof ClassLoader c ? c
        : nonNull(classpathContext != null ? asType(classpathContext)
            : stackFrame($ -> $.getDeclaringClass() != Objects.class)
                .orElseThrow(() -> runtime("Caller NOT FOUND"))
                .getDeclaringClass()).getClassLoader();
  }

  /**
   * Asserts an object reference is non-null.
   * <p>
   * This is a shorthand to explicit non-null assertion, useful to confirm expected state to
   * compiler when null check is redundant (contrary to
   * {@link java.util.Objects#requireNonNull(Object)}, which enforces null check).
   * </p>
   *
   * @apiNote
   *          <p>
   *          Depending on the compiler's nullness policies' strictness, such method may be
   *          unnecessary and more conveniently replaced by <code>@SuppressWarnings</code> (see also
   *          <a href="https://github.com/jspecify/jspecify/issues/29">JSpecify issue #29</a> for a
   *          broader discussion on the topic).
   *          </p>
   *          <p>
   *          Despite this method is accidentally named like
   *          {@link java.util.Objects#nonNull(Object)}, there is no risk of clash, as their usage
   *          contexts never overlap (BTW, the latter represents one of those ugly naming
   *          inconsistencies of the Java API, as its complement is
   *          {@link java.util.Objects#isNull(Object)}).
   *          </p>
   * @return {@code obj}
   * @see java.util.Objects#requireNonNull(Object)
   */
  @SuppressWarnings("NullAway")
  public static <T> T nonNull(@Nullable T obj) {
    assert obj != null;
    return obj;
  }

  /**
   * Wraps an object in a null-aware container.
   */
  public static <T> Optional<T> opt(@Nullable T obj) {
    return Optional.ofNullable(obj);
  }

  /**
   * Gets the object corresponding to a literal string.
   * <p>
   * NOTE: This method is complementary to {@link #literal(Object)} only for
   * {@linkplain #isBasic(Object) basic} type representations.
   * </p>
   *
   * @return
   *         <ul>
   *         <li>{@code null} — if {@code s} corresponds to {@value Strings#NULL} or is undefined
   *         ({@code null})</li>
   *         <li>{@link Boolean} — if {@code s} corresponds to a boolean literal ({@code "true"} or
   *         {@code "false"}, case-insensitive)</li>
   *         <li>{@link Number} — if {@code s} corresponds to a
   *         {@linkplain NumberUtils#createNumber(String) numeric value}</li>
   *         <li>{@link Character} — if {@code s} corresponds to a single-quoted character</li>
   *         <li>{@link String} (unescaped) — if {@code s} corresponds to a single- or double-quoted
   *         string</li>
   *         <li>{@link String} (as-is) — otherwise</li>
   *         </ul>
   * @see #literal(Object)
   */
  @SuppressWarnings("StatementSwitchToExpressionSwitch")
  public static @Nullable Object parseLiteral(@Nullable String s) {
    // Undefined, or null literal?
    if (s == null || (s = s.trim()).equals(NULL))
      return null;

    if (s.length() >= 2) {
      char c = s.charAt(0);
      switch (c) {
        case '"':
        case '\'':
          // Quoted literal?
          if (s.charAt(s.length() - 1) == c) {
            // Character literal without escape?
            if (c == SQUOTE && s.length() == 3)
              return s.charAt(1);
            // Character literal with escape?
            else if (c == SQUOTE && s.length() == 4 && s.charAt(1) == '\\')
              return s.charAt(2);
            // String literal.
            else
              return LITERAL_STRING_UNESCAPE.translate(s.substring(1, s.length() - 1));
          }
          break;
        default:
          // NOP
      }
    }

    {
      var bool = parseBoolean(s);
      // Boolean literal?
      if (bool != null)
        return bool;
    }

    try {
      // Numeric literal.
      return parseNumber(s);
    } catch (NumberFormatException ex) {
      // Generic literal.
      return s;
    }
  }

  /**
   * Gets the {@linkplain Class#getPackageName() fully-qualified class package name} of an object.
   * <p>
   * The class is resolved via {@link #asType(Object)}.
   * </p>
   *
   * @return Empty, if {@code obj} is undefined.
   */
  public static String pkg(@Nullable Object obj) {
    return pkg(fqn(obj));
  }

  /**
   * Gets the fully-qualified package name from a generic class name.
   * <p>
   * Corresponds to the {@linkplain Class#getPackageName() fully-qualified class package name};
   * enclosing classes are expected to be separated with {@code $} (for example,
   * {@code "org.pdfclown.common.util.Objects$ClassXCastException"} returns
   * {@code "org.pdfclown.common.util"}). No syntactic check is applied.
   * </p>
   *
   * @return Empty, if {@code typeName} is undefined.
   */
  public static String pkg(@Nullable String typeName) {
    return toElse(typeName, $ -> $.substring(0, lastIndexOfElse($, DOT, 0)), EMPTY);
  }

  /**
   * Gets the resource corresponding to a name.
   *
   * @param name
   *          Resource name. Absolute names can be expressed with leading slash even if
   *          {@code classpathContext} is {@link ClassLoader}.
   * @param classpathContext
   *          Object for classpath lookup (either {@link ClassLoader} or an object whose
   *          {@linkplain #asType(Object) corresponding class} is resolved from).
   * @throws ElementNotFoundException
   *           if the resource could not be found.
   * @apiNote Useful as null-safe alternative to {@link Class#getResource(String)} and
   *          {@link ClassLoader#getResource(String)}.
   * @see #findResource(String, Object)
   */
  public static URL resource(String name, Object classpathContext) {
    return findResource(name, classpathContext).orElseThrow(() -> missing(name, "resource"));
  }

  /**
   * Gets the resource stream corresponding to a name.
   *
   * @param name
   *          Resource name. Absolute names can be expressed with leading slash even if
   *          {@code classpathContext} is {@link ClassLoader}.
   * @param classpathContext
   *          Object for classpath lookup (either {@link ClassLoader} or an object whose
   *          {@linkplain #asType(Object) corresponding class} is resolved from).
   * @throws ElementNotFoundException
   *           if the resource could not be found.
   * @apiNote Useful as null-safe alternative to {@link Class#getResourceAsStream(String)} and
   *          {@link ClassLoader#getResourceAsStream(String)}.
   * @see #findResourceStream(String, Object)
   */
  public static InputStream resourceStream(String name, Object classpathContext) {
    return findResourceStream(name, classpathContext).orElseThrow(() -> missing(name, "resource"));
  }

  /**
   * Gets the shortened fully-qualified class name of an object.
   * <p>
   * The {@linkplain Class#getName() class name}, resolved via {@link #asType(Object)}, has each
   * package segment reduced to its initial character (for example,
   * {@code org.pdfclown.common.util.Objects$ClassXCastException} returns
   * {@code "o.p.c.u.Objects$ClassXCastException"}).
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @apiNote Useful for repetitive messaging, like logs, where lengthy names become noisy.
   * @see #sfqnd(Object)
   * @see #fqn(Object)
   * @see #sqn(Object)
   */
  public static String sfqn(@Nullable Object obj) {
    return doFqn(obj, true, false);
  }

  /**
   * Gets the shortened representation of a class name.
   * <p>
   * {@code typeName} has each package segment reduced to its initial character (for example,
   * {@code "org.pdfclown.common.util.Objects$ClassXCastException"} returns
   * {@code "o.p.c.u.Objects$ClassXCastException"}). No syntactic check is applied.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @apiNote Useful for repetitive messaging, like logs, where lengthy names become noisy.
   * @see #sfqnd(String)
   * @see #sqn(String)
   */
  public static String sfqn(@Nullable String typeName) {
    return doFqn(typeName, true, false);
  }

  /**
   * Gets the shortened dotted fully-qualified class name of an object.
   * <p>
   * The {@linkplain Class#getName() class name}, resolved via {@link #asType(Object)}, has each
   * package segment reduced to its initial character, then its inner-class binary name separators
   * ($) replaced with dots (for example,
   * {@code org.pdfclown.common.util.Objects$ClassXCastException} returns
   * {@code "o.p.c.u.Objects.ClassXCastException"}).
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @apiNote Useful for repetitive messaging, like logs, where lengthy names become noisy.
   * @see #sfqn(Object)
   * @see #fqnd(Object)
   * @see #sqnd(Object)
   */
  public static String sfqnd(@Nullable Object obj) {
    return doFqn(obj, true, true);
  }

  /**
   * Gets the shortened dotted representation of a class name.
   * <p>
   * {@code typeName} has each package segment reduced to its initial character, then its
   * inner-class binary name separators ($) replaced with dots (for example,
   * {@code "org.pdfclown.common.util.Objects$ClassXCastException"} returns
   * {@code "o.p.c.u.Objects.ClassXCastException"}). No syntactic check is applied.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @apiNote Useful for repetitive messaging, like logs, where lengthy names become noisy.
   * @see #sfqn(String)
   * @see #fqnd(String)
   * @see #sqnd(String)
   */
  public static String sfqnd(@Nullable String typeName) {
    return doFqn(typeName, true, true);
  }

  /**
   * Gets the simple class name of an object.
   * <p>
   * Corresponds to the {@linkplain Class#getSimpleName() simple class name}. The class is resolved
   * via {@link #asType(Object)}.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @see #sqn(Object)
   * @see #sqnd(Object)
   * @see #fqn(Object)
   * @see #sfqn(Object)
   */
  public static String simpleName(@Nullable Object obj) {
    return toElse(asType(obj), Class::getSimpleName, NULL);
  }

  /**
   * Gets the simple class name from a generic class name.
   * <p>
   * Corresponds to the {@linkplain Class#getSimpleName() simple class name}. Supports both binary
   * (dollar-separated) and plain (dot-separated) names, but no syntactic check is applied.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @see #sqn(String)
   * @see #sqnd(String)
   * @see #sfqn(String)
   */
  public static String simpleName(@Nullable String typeName) {
    return toElse(typeName, $ -> $.substring(lastIndexOfAny($, new int[] { DOT, DOLLAR }) + 1),
        NULL);
  }

  /**
   * Gets the simply-qualified class name of an object.
   * <p>
   * The {@linkplain Class#getSimpleName() simple class name}, resolved via {@link #asType(Object)},
   * is qualified with its enclosing classes till the top level (for example,
   * {@code org.pdfclown.common.util.Objects$ClassXCastException} returns
   * {@code "Objects$ClassXCastException"}).
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @see #sqnd(Object)
   * @see #fqn(Object)
   * @see #sfqn(Object)
   */
  public static String sqn(@Nullable Object obj) {
    return doSqn(obj, false);
  }

  /**
   * Gets the simply-qualified class name from a binary class name.
   * <p>
   * Corresponds to the {@linkplain Class#getSimpleName() simple class name} qualified with its
   * enclosing classes till the top level (for example,
   * {@code "org.pdfclown.common.util.Objects$ClassXCastException"} returns
   * {@code "Objects$ClassXCastException"}). No syntactic check is applied.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @see #sqnd(String)
   * @see #sfqn(String)
   */
  public static String sqn(@Nullable String typeName) {
    return doSqn(typeName, false);
  }

  /**
   * Gets the dotted simply-qualified class name of an object.
   * <p>
   * The {@linkplain Class#getSimpleName() simple class name}, resolved via {@link #asType(Object)},
   * is qualified with its enclosing classes till the top level, replacing inner-class binary name
   * separators ($) with dots (for example,
   * {@code org.pdfclown.common.util.Objects$ClassXCastException} returns
   * {@code "Objects.ClassXCastException"}).
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code obj} is undefined.
   * @see #sqn(Object)
   * @see #fqnd(Object)
   * @see #sfqnd(Object)
   */
  public static String sqnd(@Nullable Object obj) {
    return doSqn(obj, true);
  }

  /**
   * Gets the dotted simply-qualified class name from a binary class name.
   * <p>
   * Corresponds to the {@linkplain Class#getSimpleName() simple class name} qualified with its
   * enclosing classes till the top level, replacing inner-class binary name separators ($) with
   * dots (for example, {@code "org.pdfclown.common.util.Objects$ClassXCastException"} returns
   * {@code "Objects.ClassXCastException"}). No syntactic check is applied.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @see #sqn(String)
   * @see #fqnd(String)
   * @see #sfqnd(String)
   */
  public static String sqnd(@Nullable String typeName) {
    return doSqn(typeName, true);
  }

  /**
   * Gets the dotted simply-qualified class name from a generic class name.
   * <p>
   * Corresponds to the {@linkplain Class#getSimpleName() simple class name} qualified with its
   * enclosing classes till the top level; if it contains any inner-class binary name separator ($),
   * behaves like {@link #sqnd(String)}, otherwise strips the {@code packageName}.
   * </p>
   *
   * @return {@value Strings#NULL}, if {@code typeName} is undefined.
   * @throws IllegalArgumentException
   *           if {@code packageName} is needed for resolution yet incompatible with
   *           {@code typeName}.
   */
  public static String sqnd(@Nullable String typeName, String packageName) {
    if (typeName == null)
      return NULL;
    else if (found(typeName.indexOf(DOLLAR)))
      return sqnd(typeName);
    else if (packageName.isEmpty())
      return typeName;
    else if (typeName.length() > packageName.length() && typeName.startsWith(packageName)
        && typeName.charAt(packageName.length()) == DOT)
      return typeName.substring(packageName.length() + 1);
    else
      throw wrongArg("packageName", packageName, "incompatible with `typeName` ({})",
          textLiteral(typeName));
  }

  /**
   * Maps an object to its literal string representation if primitive, otherwise to its simple
   * string representation, elements inclusive (in case of array, {@linkplain Collection collection}
   * or {@linkplain Map map}), normalized to ensure stability across executions and systems.
   * <p>
   * Supported cases:
   * </p>
   * <ul>
   * <li>floating-point numbers: exponential notation with up to 10 digit precision in case of more
   * than 5 decimal places</li>
   * <li>arrays: items are mapped to their stable string representation</li>
   * <li>{@linkplain Collection collection}s: elements are mapped to their stable string
   * representation, then, in case of {@linkplain Set set}, they are sorted</li>
   * <li>{@linkplain Map map}s: keys and values are mapped to their stable string representation,
   * then entries are sorted by key</li>
   * <li>any other object: the hexadecimal representation of the object's hash code
   * (<code>"@[0-9a-fA-F]+$"</code>, see {@link Object#toString()}) is removed</li>
   * </ul>
   *
   * @return Same as {@link #deepLiteral(Object)}, except stability.
   * @apiNote Useful for test reproducibility.
   */
  public static String stableLiteral(@Nullable Object obj) {
    if (obj instanceof Float f) {
      if (!Float.isNaN(f) && !Float.isInfinite(f))
        return FORMATTER__STABLE_DECIMAL.get().apply(f)
            + "F" /*
                   * NOTE: Literal float MUST be marked by suffix to override default double type
                   */;
    } else if (obj instanceof Double d) {
      if (!Double.isNaN(d) && !Double.isInfinite(d))
        return FORMATTER__STABLE_DECIMAL.get().apply(d);
    } else if (obj instanceof Set<?> s) {
      return s.stream()
          .map(Objects::stableLiteral)
          .sorted()
          .collect(joining(S + COMMA + SPACE, S + SQUARE_BRACKET_OPEN, S + SQUARE_BRACKET_CLOSE));
    } else if (obj instanceof Map<?, ?> m)
      return m.entrySet().stream()
          .map($ -> stableLiteral($.getKey()) + EQUAL + stableLiteral($.getValue()))
          .sorted()
          .collect(joining(S + COMMA + SPACE, S + CURLY_BRACE_OPEN, S + CURLY_BRACE_CLOSE));

    return deepLiteral(obj, Objects::stableLiteral,
        $ -> PATTERN__TO_STRING_OBJID.matcher($.toString()).replaceAll(EMPTY));
  }

  /**
   * Gets type descendants available on a classpath.
   *
   * @param type
   *          Type (either class or interface) whose descendants are searched.
   * @param context
   *          Classpath context where to search the descendants (see {@link #types(ClassLoader)}).
   * @see #superTypes(Class)
   * @see #enclosingTypes(Class, boolean)
   */
  public static <T> Stream<Class<? extends T>> subTypes(Class<T> type, ScanResult context) {
    return (type.isInterface()
        ? context.getClassesImplementing(type)
        : context.getSubclasses(type)).stream()
            .map(ClassInfo::loadClass)
            .map($ -> $.asSubclass(type));
  }

  /**
   * Gets type ancestors, ordered by {@linkplain Comparators#hierarchicalType() default comparator}.
   *
   * @param type
   *          Type (either class or interface) whose ancestors are searched.
   * @see #subTypes(Class, ScanResult)
   * @see #enclosingTypes(Class, boolean)
   */
  @SuppressWarnings("rawtypes")
  public static Stream<Class> superTypes(Class type) {
    return superTypes(type, hierarchicalType());
  }

  /**
   * Gets type ancestors, ordered by a comparator.
   *
   * @param type
   *          Type (either class or interface) whose ancestors are searched.
   * @see #subTypes(Class, ScanResult)
   * @see #enclosingTypes(Class, boolean)
   */
  @SuppressWarnings("rawtypes")
  public static Stream<Class> superTypes(Class type, HierarchicalTypeComparator comparator) {
    return superTypes(type, comparator, Set.of(), false);
  }

  /**
   * Gets type ancestors, ordered by a comparator.
   *
   * @param type
   *          Type (either class or interface) whose ancestors are searched.
   * @param stoppers
   *          Types at which to stop ancestor hierarchy traversal.
   * @param stopperExclusive
   *          Whether stopped types are excluded from returned ancestors.
   * @see #subTypes(Class, ScanResult)
   * @see #enclosingTypes(Class, boolean)
   */
  @SuppressWarnings("rawtypes")
  public static Stream<Class> superTypes(Class type, HierarchicalTypeComparator comparator,
      Set<Class> stoppers, boolean stopperExclusive) {
    var ret = new TreeSet<>(comparator);

    // 1. Interfaces related to `type`.
    for (var e : type.getInterfaces()) {
      collectTypeAndAncestorInterfaces(e, ret, stoppers, stopperExclusive);
    }

    // 2. Ancestor concrete types and related interfaces.
    Class superType = type;
    //noinspection StatementWithEmptyBody
    while ((superType = superType.getSuperclass()) != null
        && collectTypeAndAncestorInterfaces(superType, ret, stoppers, stopperExclusive)) {
      // NOP
    }
    return ret.stream();
  }

  /**
   * Maps an object to its literal string representation for text messages.
   *
   * @return Same as {@link #basicLiteral(Object)}, except certain types ({@link File},
   *         {@link Path}) are still represented like literal {@code String} for convenience.
   * @see #literal(Object)
   * @see #basicLiteral(Object)
   * @see #deepLiteral(Object)
   * @see #stableLiteral(Object)
   */
  public static String textLiteral(@Nullable Object obj) {
    return literal(obj, $ -> $ instanceof File || $ instanceof Path ? literal($.toString())
        : $.toString());
  }

  /**
   * Maps an object to its string representation, ensuring it is qualified at least with its
   * {@linkplain Class#getSimpleName() simple class name}.
   *
   * @return {@code obj.}{@link Object#toString() toString()}, retaining its qualification or
   *         applying {@code sqnd(obj)} if missing, and wrapping its attributes with square brackets
   *         if parentheses are missing.
   */
  @SuppressWarnings("StatementSwitchToExpressionSwitch")
  public static String toQualifiedString(@Nullable Object obj) {
    if (obj == null)
      return NULL;

    return Patterns.match(PATTERN__QUALIFIED_TO_STRING, obj.toString())
        .map($ -> {
          String simpleName = obj.getClass().getSimpleName();
          String namePart = ($.group(1).endsWith(simpleName)
              && ($.group(1).length() == simpleName.length()
                  || anyThat($.group(1).charAt($.group(1).length() - simpleName.length() - 1),
                      java.util.Objects::equals, DOT, DOLLAR)))
                          ? $.group(1)
                          : EMPTY;
          String attrPart = stripToEmpty(!namePart.isEmpty() ? $.group(2) : $.group());
          if (!attrPart.isEmpty()) {
            switch (attrPart.charAt(0)) {
              case ROUND_BRACKET_OPEN:
              case SQUARE_BRACKET_OPEN:
              case CURLY_BRACE_OPEN:
                // NOP
                break;
              default:
                attrPart = TO_STRING_OPEN + attrPart + TO_STRING_CLOSE;
            }
          }
          return (!namePart.isEmpty() ? namePart : sqnd(obj)) + attrPart;
        })
        .orElseThrow();
  }

  /**
   * Maps an object to its string representation, normalizing its qualification with the
   * {@linkplain #sqnd(Object) dotted simply-qualified class name}.
   *
   * @return {@code obj.}{@link Object#toString() toString()}, replacing its qualification with
   *         {@code sqnd(obj)}, and wrapping its attributes with square brackets if parentheses are
   *         missing.
   */
  @SuppressWarnings("StatementSwitchToExpressionSwitch")
  public static String toSqnQualifiedString(@Nullable Object obj) {
    if (obj == null)
      return NULL;

    return Patterns.match(PATTERN__QUALIFIED_TO_STRING, obj.toString())
        .map($ -> {
          String attrPart = stripToEmpty(
              $.group(1).endsWith(obj.getClass().getSimpleName()) ? $.group(2) : $.group());
          if (!attrPart.isEmpty()) {
            switch (attrPart.charAt(0)) {
              case ROUND_BRACKET_OPEN:
              case SQUARE_BRACKET_OPEN:
              case CURLY_BRACE_OPEN:
                // NOP
                break;
              default:
                attrPart = TO_STRING_OPEN + attrPart + TO_STRING_CLOSE;
            }
          }
          return sqnd(obj) + attrPart;
        })
        .orElseThrow();
  }

  /**
   * Gets the string representation of an object, normalized to ensure stability across executions
   * and systems.
   * <p>
   * Supported cases:
   * </p>
   * <ul>
   * <li>floating-point numbers: exponential notation with up to 10 digit precision in case of more
   * than 5 decimal places</li>
   * <li>arrays: items are mapped to their stable string representation</li>
   * <li>{@linkplain Collection collection}s: elements are mapped to their stable string
   * representation, then, in case of {@linkplain Set set}, they are sorted</li>
   * <li>{@linkplain Map map}s: keys and values are mapped to their stable string representation,
   * then entries are sorted by key</li>
   * <li>any other object: the hexadecimal representation of the object's hash code
   * (<code>"@[0-9a-fA-F]+$"</code>, see {@link Object#toString()}) is removed</li>
   * </ul>
   *
   * @apiNote Useful for test reproducibility.
   */
  public static String toStableString(@Nullable Object obj) {
    if (obj == null)
      return NULL;
    else if (obj instanceof Number n)
      return FORMATTER__STABLE_DECIMAL.get().apply(n);
    else if (obj instanceof Collection<?> c) {
      var stream = c.stream()
          .map(Objects::toStableString);
      if (c instanceof Set<?>) {
        stream = stream.sorted();
      }
      return stream
          .collect(joining(S + COMMA + SPACE, S + SQUARE_BRACKET_OPEN, S + SQUARE_BRACKET_CLOSE));
    } else if (obj instanceof Map<?, ?> m)
      return m.entrySet().stream()
          .map($ -> toStableString($.getKey()) + EQUAL + toStableString($.getValue()))
          .sorted()
          .collect(joining(S + COMMA + SPACE, S + CURLY_BRACE_OPEN, S + CURLY_BRACE_CLOSE));
    else if (obj.getClass().isArray())
      return Streams.fromArray(obj)
          .map(Objects::toStableString)
          .collect(joining(S + COMMA + SPACE, S + SQUARE_BRACKET_OPEN, S + SQUARE_BRACKET_CLOSE));
    else
      return PATTERN__TO_STRING_OBJID.matcher(obj.toString()).replaceAll(EMPTY);
  }

  /**
   * {@jada.doc} Gets the string representation of an object, along with its properties.
   * {@jada.doc END}
   *
   * @param properties
   *          Properties (key-value pairs; keys MUST be non-null {@link String}).
   * @throws ClassCastException
   *           if keys are not {@link String}.
   */
  public static <A extends Appendable> A toStringWithProperties(A a, Object obj,
      @Nullable Object... properties) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN);
    for (int i = 0; i < properties.length;) {
      if (i > 0) {
        a.append(TO_STRING_PROPERTY_LIST_SEPARATOR);
      }
      a.append((String) properties[i++] /* key */).append(TO_STRING_PROPERTY_SEPARATOR)
          .append(java.util.Objects.toString(properties[i++]) /* value */);
    }
    a.append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithProperties(A a, Object obj, String key1,
      @Nullable Object value1) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN)
        .append(key1).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value1))
        .append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithProperties(A a, Object obj, String key1,
      @Nullable Object value1, String key2, @Nullable Object value2) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN)
        .append(key1).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value1)).append(TO_STRING_PROPERTY_LIST_SEPARATOR)
        .append(key2).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value2))
        .append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithProperties(A a, Object obj, String key1,
      @Nullable Object value1, String key2, @Nullable Object value2, String key3,
      @Nullable Object value3) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN)
        .append(key1).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value1)).append(TO_STRING_PROPERTY_LIST_SEPARATOR)
        .append(key2).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value2)).append(TO_STRING_PROPERTY_LIST_SEPARATOR)
        .append(key3).append(TO_STRING_PROPERTY_SEPARATOR)
        .append(java.util.Objects.toString(value3))
        .append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   *
   * @param properties
   *          Properties (key-value pairs; keys MUST be non-null {@link String}).
   * @throws ClassCastException
   *           if keys are not {@link String}.
   */
  public static String toStringWithProperties(Object obj, @Nullable Object... properties) {
    try {
      return toStringWithProperties(new StringBuilder(), obj, properties).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static String toStringWithProperties(Object obj, String key1, @Nullable Object value1) {
    try {
      return toStringWithProperties(new StringBuilder(), obj, key1, value1).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static String toStringWithProperties(Object obj, String key1, @Nullable Object value1,
      String key2, @Nullable Object value2) {
    try {
      return toStringWithProperties(new StringBuilder(), obj, key1, value1, key2, value2)
          .toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its properties.
   * {@jada.reuseDoc END}
   */
  public static String toStringWithProperties(Object obj, String key1, @Nullable Object value1,
      String key2, @Nullable Object value2, String key3, @Nullable Object value3) {
    try {
      return toStringWithProperties(new StringBuilder(), obj, key1, value1, key2, value2, key3,
          value3).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.doc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.doc END}
   */
  public static <A extends Appendable> A toStringWithValues(A a, Object obj,
      @Nullable Object... values) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN);
    var filled = false;
    for (var value : values) {
      if (value == null) {
        continue;
      }

      if (filled) {
        a.append(TO_STRING_VALUE_LIST_SEPARATOR);
      }
      a.append(java.util.Objects.toString(value));
      filled = true;
    }
    a.append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithValues(A a, Object obj, @Nullable Object value)
      throws IOException {
    a.append(sqnd(obj));
    if (value instanceof Collection || value instanceof Map) {
      a.append(java.util.Objects.toString(value));
    } else {
      a.append(TO_STRING_OPEN);
      if (value != null) {
        a.append(java.util.Objects.toString(value));
      }
      a.append(TO_STRING_CLOSE);
    }
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithValues(A a, Object obj,
      @Nullable Object value1, @Nullable Object value2) throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN);
    var filled = false;
    if (value1 != null) {
      filled = true;
      a.append(java.util.Objects.toString(value1));
    }
    if (value2 != null) {
      if (filled) {
        a.append(TO_STRING_VALUE_LIST_SEPARATOR);
      }
      a.append(java.util.Objects.toString(value2));
    }
    a.append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static <A extends Appendable> A toStringWithValues(A a, Object obj,
      @Nullable Object value1, @Nullable Object value2, @Nullable Object value3)
      throws IOException {
    a.append(sqnd(obj)).append(TO_STRING_OPEN);
    var filled = false;
    if (value1 != null) {
      filled = true;
      a.append(java.util.Objects.toString(value1));
    }
    if (value2 != null) {
      if (filled) {
        a.append(TO_STRING_VALUE_LIST_SEPARATOR);
      } else {
        filled = true;
      }
      a.append(java.util.Objects.toString(value2));
    }
    if (value3 != null) {
      if (filled) {
        a.append(TO_STRING_VALUE_LIST_SEPARATOR);
      }
      a.append(java.util.Objects.toString(value3));
    }
    a.append(TO_STRING_CLOSE);
    return a;
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static String toStringWithValues(Object obj, @Nullable Object... values) {
    try {
      return toStringWithValues(new StringBuilder(), obj, values).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static String toStringWithValues(Object obj, @Nullable Object value) {
    try {
      return toStringWithValues(new StringBuilder(), obj, value).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static String toStringWithValues(Object obj, @Nullable Object value1,
      @Nullable Object value2) {
    try {
      return toStringWithValues(new StringBuilder(), obj, value1, value2).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * {@jada.reuseDoc} Gets the string representation of an object, along with its values.
   * <p>
   * NOTE: {@code null} values are ignored.
   * </p>
   * {@jada.reuseDoc END}
   */
  public static String toStringWithValues(Object obj, @Nullable Object value1,
      @Nullable Object value2, @Nullable Object value3) {
    try {
      return toStringWithValues(new StringBuilder(), obj, value1, value2, value3).toString();
    } catch (IOException ex) {
      throw runtime(ex);
    }
  }

  /**
   * Casts an object to a target type, if compatible.
   * <p>
   * Contrary to {@link Class#cast(Object)}, this method is safe without assignment compatibility.
   * </p>
   *
   * @return {@code null}, if {@code obj} is assignment-incompatible with {@code type}.
   */
  @SuppressWarnings("unchecked")
  public static <T, R extends T> @Nullable R tryCast(@Nullable T obj, Class<R> type) {
    return type.isInstance(obj) ? (R) obj : null;
  }

  /**
   * Initializes a class.
   * <p>
   * Contrary to {@link Class#forName(String)}, this is safe from exceptions.
   * </p>
   *
   * @param type
   *          Class to initialize.
   * @return {@code type} ({@code null}, if class initialization failed).
   * @see #init(Class)
   */
  public static @Nullable Class<?> tryInit(Class<?> type) {
    return tryInit(type.getName(), type);
  }

  /**
   * Initializes a class.
   * <p>
   * Contrary to {@link Class#forName(String)}, this is safe from exceptions.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to initialize.
   * @return Initialized class ({@code null}, if class initialization failed).
   * @see #init(String)
   * @see #tryType(String)
   */
  public static @Nullable Class<?> tryInit(String typeName) {
    return tryInit(typeName, null);
  }

  /**
   * Initializes a class.
   * <p>
   * Contrary to {@link Class#forName(String, boolean, ClassLoader) Class.forName(typeName, true,
   * classLoader)}, it is safe from exceptions.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to initialize.
   * @param classpathContext
   *          Object whose {@link ClassLoader} must be used as loading context ({@code null}, to
   *          resolve with the class loader of the current (that is, calling) class).
   * @return Initialized class ({@code null}, if class initialization failed).
   * @see #init(String, Object)
   * @see #tryType(String, Object)
   */
  public static @Nullable Class<?> tryInit(String typeName, @Nullable Object classpathContext) {
    return doLoadType(typeName, true, classpathContext, false);
  }

  /**
   * Gets the class corresponding to a name, resolved in the loading context of the current (that
   * is, calling) class.
   * <p>
   * NOTE: The class is NOT initialized.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to load.
   * @return {@code null}, if no class matched {@code name}.
   * @see #type(String)
   * @see #tryInit(String)
   */
  public static @Nullable Class<?> tryType(String typeName) {
    return tryType(typeName, null);
  }

  /**
   * Gets the class corresponding to a name, resolved in the given loading context.
   * <p>
   * NOTE: The class is NOT initialized.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to load.
   * @param classpathContext
   *          Object whose {@link ClassLoader} must be used as loading context ({@code null}, to
   *          resolve with the class loader of the current (that is, calling) class).
   * @return {@code null}, if no class matched {@code name}.
   * @see #type(String, Object)
   * @see #tryInit(String, Object)
   */
  public static @Nullable Class<?> tryType(String typeName, @Nullable Object classpathContext) {
    return doLoadType(typeName, false, classpathContext, false);
  }

  /**
   * Gets the class of an object.
   *
   * @see #asType(Object)
   */
  public static @PolyNull @Nullable Class<?> type(@PolyNull @Nullable Object obj) {
    return obj != null ? obj.getClass() : null;
  }

  /**
   * Gets the class corresponding to a name, resolved in the loading context of the current (that
   * is, calling) class.
   * <p>
   * NOTE: The class is NOT initialized.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to load.
   * @return Loaded class.
   * @throws RuntimeException
   *           if class loading failed.
   * @see #tryType(String)
   * @see #init(String)
   */
  public static Class<?> type(String typeName) {
    return type(typeName, null);
  }

  /**
   * Gets the class corresponding to a name, resolved in the given loading context.
   * <p>
   * NOTE: The class is NOT initialized.
   * </p>
   *
   * @param typeName
   *          Fully-qualified name of the class to load.
   * @param classpathContext
   *          Object whose {@link ClassLoader} must be used as loading context ({@code null}, to
   *          resolve with the class loader of the current (that is, calling) class).
   * @return Loaded class.
   * @throws RuntimeException
   *           if class loading failed.
   * @see #tryType(String, Object)
   * @see #init(String, Object)
   */
  public static Class<?> type(String typeName, @Nullable Object classpathContext) {
    return nonNull(doLoadType(typeName, false, classpathContext, true));
  }

  /**
   * Gets the types available on the classpath accessible from a class loader.
   * <p>
   * NOTE: For the principle of least surprise, the system libraries are included in the searched
   * classpath, to ensure access to full class graphs. Depending on users' requirements, though,
   * this may be overkill; in such case, users should build their own configuration, like so:
   * </p>
   * <pre class="lang-java"><code>
   * import io.github.classgraph.ClassGraph;
   * import io.github.classgraph.ScanResult;
   *
   * Class myClass = . . .;
   * ScanResult context = new ClassGraph()
   *     .enableClassInfo()
   *     .addClassLoader(myClass.getClassLoader())
   *     . . .
   *     .scan();</code></pre>
   */
  public static ScanResult types(ClassLoader loader) {
    return new ClassGraph()
        .enableClassInfo()
        .enableSystemJarsAndModules()
        .addClassLoader(loader)
        .scan();
  }

  /**
   * Cross-casts an object to the caller's {@linkplain ClassLoader class loader}. {@jada.reuseDoc}
   * <p>
   * Split types (that is, binary-incompatible types with same fully-qualified name and different
   * class loaders) are transparently bridged through proxy, providing a convenient alternative to
   * manual reflection.
   * </p>
   * <img src="doc-files/proxy.svg" alt="UML diagram of object proxy">
   * <p>
   * <span class="warning">WARNING: DO NOT call this method via method reference (that is,
   * {@code Objects::xcast}), as it disrupts call stack resolution.</span>
   * </p>
   * {@jada.reuseDoc END}
   *
   * @param <T>
   *          Target type (useful for final casting, but irrelevant for actual cross-casting).
   * @param obj
   *          Source object.
   * @throws ClassXCastException
   *           if {@code obj} has no corresponding type in target class loader context.
   * @see #xflat(Object)
   * @see #xinstanceof(Object, Class)
   */
  @SuppressWarnings("TypeParameterUnusedInFormals")
  public static <T> @PolyNull @Nullable T xcast(@PolyNull @Nullable Object obj) {
    return xcast(obj, null);
  }

  /**
   * Cross-casts an object to the target {@linkplain ClassLoader class loader}. {@jada.reuseDoc}
   * <p>
   * Split types (that is, binary-incompatible types with same fully-qualified name and different
   * class loaders) are transparently bridged through proxy, providing a convenient alternative to
   * manual reflection.
   * </p>
   * <img src="doc-files/proxy.svg" alt="UML diagram of object proxy">
   * <p>
   * <span class="warning">WARNING: DO NOT call this method via method reference (that is,
   * {@code Objects::xcast}), as it disrupts call stack resolution.</span>
   * </p>
   * {@jada.reuseDoc END}
   *
   * @param <T>
   *          Target type (useful for final casting, but irrelevant for actual cross-casting).
   * @param obj
   *          Source object.
   * @param classpathContext
   *          Object whose class loader must be used as target ({@code null}, for the caller's class
   *          loader).
   * @throws ClassXCastException
   *           if {@code obj} has no corresponding type in target class loader context.
   * @see #xflat(Object)
   * @see #xinstanceof(Object, Class)
   */
  @SuppressWarnings("TypeParameterUnusedInFormals")
  public static <T> @PolyNull @Nullable T xcast(@PolyNull @Nullable Object obj,
      @Nullable Object classpathContext) {
    return xcast(obj, classpathContext, null);
  }

  /**
   * Flattens an object, extracting the source object (proxy base) in case of
   * {@linkplain #xcast(Object, Object) cross-cast proxy}.
   *
   * @see #xcast(Object, Object)
   */
  @SuppressWarnings({ "TypeParameterUnusedInFormals", "unchecked" })
  public static <T> @PolyNull @Nullable T xflat(@PolyNull @Nullable Object obj) {
    if (obj == null)
      return null;

    try {
      // Try to extract the source object (proxy base)!
      Field baseField = obj.getClass().getField("proxyBase");
      return (T) baseField.get(obj);
    } catch (NoSuchFieldException | SecurityException | IllegalArgumentException
        | IllegalAccessException ex) {
      // No cross-cast proxy, just a regular object.
      return (T) obj;
    }
  }

  /**
   * Gets whether an object is a cross-instance of the type.
   * <p>
   * A {@linkplain #xcast(Object, Object) cross-instance} is a superset of a regular instance: it
   * encompasses both its own class hierarchy and the class hierarchies of its split types (that is,
   * binary-incompatible types with same fully-qualified name and different {@linkplain ClassLoader
   * class loader}s). With the regular {@code instanceof} operator, an object can relate only to the
   * class hierarchy within its own class loader; on the contrary, this method takes care to
   * cross-cast {@code obj} to the same class loader as {@code type} before evaluating it.
   * </p>
   *
   * @param type
   *          Supertype candidate (the evaluation happens within its class loader).
   * @implNote {@code obj} is {@linkplain #xflat(Object) flattened} to extract the source object
   *           (proxy base), then its type is cross-cast to {@code type}'s class loader, and
   *           evaluated.
   * @see #xcast(Object, Object)
   */
  public static boolean xinstanceof(@Nullable Object obj, Class<?> type) {
    if (obj == null)
      return false /* Same as regular `instanceof` */;

    requireNonNull(type, "`type`");

    // Extract the source object!
    Object base = nonNull(xflat(obj));

    // Cross-cast the source type to target type's class loader!
    Class<?> xbaseType = nonNull(xcast(base.getClass(), type));

    return type.isAssignableFrom(xbaseType);
  }

  /**
   * Recursively collects a type and its interfaces until stopped.
   * <p>
   * If {@code type} is contained in {@code stoppers}, this operation stops; in such case,
   * {@code type} is collected only if not {@code stopperExclusive}, while its interfaces are
   * ignored.
   * </p>
   *
   * @param ancestors
   *          Target collection.
   * @param stoppers
   *          Types at which to stop ancestor hierarchy traversal.
   * @param stopperExclusive
   *          Whether stopped types are excluded from iterated ancestors.
   * @return Whether this operation completed (that is, it wasn't stopped).
   */
  @SuppressWarnings("rawtypes")
  private static boolean collectTypeAndAncestorInterfaces(Class type, Set<Class> ancestors,
      Set<Class> stoppers, boolean stopperExclusive) {
    var ret = !stoppers.contains(type);
    if ((ret || !stopperExclusive) && ancestors.add(type)) {
      if (ret) {
        for (var e : type.getInterfaces()) {
          collectTypeAndAncestorInterfaces(e, ancestors, stoppers, stopperExclusive);
        }
      }
    }
    return ret;
  }

  private static <R, T> boolean deepEqualsCollection(Collection<@Nullable R> c1,
      Collection<@Nullable R> c2, Class<R> baseRefType,
      Function<? super @Nullable R, @Nullable T> resolver, boolean raw) {
    if (c1.size() != c2.size())
      return false;

    /*
     * TODO: Unordered comparison is painfully inefficient (O = c1.size * c2.size / 2), needs
     * sorting via custom comparator.
     */
    List<T> oc2 = c2.stream().map(resolver).collect(Collectors.toList());
    for (R r1 : c1) {
      T o1 = resolver.apply(r1);
      Iterator<T> itr2 = oc2.iterator();
      if (itr2.hasNext()) {
        T o2 = itr2.next();
        if (!deepEquals(o1, o2, baseRefType, resolver, raw))
          return false;

        itr2.remove();
      }
    }
    return true;
  }

  private static <R, T> boolean deepEqualsList(List<@Nullable R> l1, List<@Nullable R> l2,
      Class<R> baseRefType, Function<? super @Nullable R, @Nullable T> resolver, boolean raw) {
    if (l1.size() != l2.size())
      return false;

    for (int i = 0, size = l1.size(); i < size; i++) {
      if (!deepEqualsRef(l1.get(i), l2.get(i), baseRefType, resolver, raw))
        return false;
    }
    return true;
  }

  private static <R, T> boolean deepEqualsMap(Map<?, @Nullable R> m1, Map<?, @Nullable R> m2,
      Class<R> baseRefType, Function<? super @Nullable R, @Nullable T> resolver, boolean raw) {
    if (m1.size() != m2.size())
      return false;

    for (Object key : m1.keySet()) {
      if (!deepEqualsRef(m1.get(key), m2.get(key), baseRefType, resolver, raw))
        return false;
    }
    return true;
  }

  private static String doFqn(@Nullable Object obj, boolean shortened, boolean dotted) {
    return doFqn(toOrNull(asType(obj), Class::getName), shortened, dotted);
  }

  private static String doFqn(@Nullable String typeName, boolean shortened, boolean dotted) {
    if (typeName == null)
      return NULL;

    if (shortened) {
      typeName = ClassUtils.getAbbreviatedName(typeName, 1);
    }
    if (dotted) {
      typeName = typeName.replace(DOLLAR, DOT);
    }
    return typeName;
  }

  private static @Nullable Class<?> doLoadType(String name, boolean initialized,
      @Nullable Object classpathContext, boolean throwable) {
    ClassLoader loader = loader(classpathContext);
    try {
      return Class.forName(name, initialized, loader);
    } catch (ClassNotFoundException ex) {
      if (throwable)
        throw runtime(ex);
      else
        return null;
    }
  }

  private static String doSqn(@Nullable Object obj, boolean dotted) {
    return doSqn(doFqn(obj, false, false), dotted);
  }

  private static String doSqn(@Nullable String typeName, boolean dotted) {
    return doFqn(toOrNull(typeName, $ -> $.substring($.lastIndexOf(DOT) + 1)), false, dotted);
  }

  @SuppressWarnings("ReturnValueIgnored")
  private static boolean isAutoInstantiable(Class<?> type) {
    try {
      type.getDeclaredConstructor();
      return true;
    } catch (NoSuchMethodException | SecurityException e) {
      return false;
    }
  }

  /**
   * Cross-casts an object to the target {@linkplain ClassLoader class loader}. {@jada.doc}
   * <p>
   * Split types (that is, binary-incompatible types with same fully-qualified name and different
   * class loaders) are transparently bridged through proxy, providing a convenient alternative to
   * manual reflection.
   * </p>
   * <img src="doc-files/proxy.svg" alt="UML diagram of object proxy">
   * <p>
   * <span class="warning">WARNING: DO NOT call this method via method reference (that is,
   * {@code Objects::xcast}), as it disrupts call stack resolution.</span>
   * </p>
   * {@jada.doc END}
   *
   * @param <T>
   *          Target type (useful for final casting, but irrelevant for actual cross-casting).
   * @param obj
   *          Source object.
   * @param classpathContext
   *          Object whose class loader must be used as target ({@code null}, for the caller's class
   *          loader).
   * @param targetTypeHint
   *          Suggested target cast type. Useful whenever {@code obj} may be an instance of a
   *          subclass of an expected type, like a parameter type in a target method (the assumption
   *          is that the target method shall work with the interface of the parameter type only,
   *          without casting to any of its subclasses, so the proxy can implement just that
   *          interface — if that's not the case, such subclasses must be added to the classpath
   *          visible to the target class loader).
   * @throws ClassXCastException
   *           if {@code obj} has no corresponding type in target class loader context.
   */
  @SuppressWarnings({ "unchecked", "rawtypes", "TypeParameterUnusedInFormals" })
  private static <T> @PolyNull @Nullable T xcast(@PolyNull @Nullable Object obj,
      final @Nullable Object classpathContext, final @Nullable Class<?> targetTypeHint) {
    if (obj == null)
      return null;

    ClassLoader targetLoader = loader(classpathContext);

    if (obj instanceof Class<?> type) {
      if (type.isPrimitive())
        return (T) type;
      else if (type.isArray()) {
        Class<?> targetComponentType = type(type.getComponentType().getName(), targetLoader);
        return (T) (targetComponentType == type.getComponentType() ? type
            : Array.newInstance(targetComponentType, 0).getClass());
      } else {
        String fqn = type.getName();
        return (T) requireNonNullElseThrow(type(fqn, targetLoader),
            () -> new ClassXCastException("`%s` has no corresponding type in target class loader"
                .formatted(fqn)));
      }
    }

    // Extract the source object in case `obj` is a proxy!
    obj = nonNull(xflat(obj));

    final Class<?> objType = obj.getClass();
    // Source object is array?
    if (objType.isArray())
      return (T) xcastArray((Object[]) obj, targetLoader, null);
    // Source object is enum?
    else if (objType.isEnum())
      return (T) Enum.valueOf((Class<Enum>) (targetTypeHint != null && targetTypeHint.isEnum()
          ? targetTypeHint
          : type(objType.getName(), targetLoader)), ((Enum<?>) obj).name());
    // Source object is compatible with target?
    else if (objType == type(objType.getName(), targetLoader))
      return (T) obj;

    var proxySpace = proxySpaces.computeIfAbsent(targetLoader, $k -> new ProxySpace());

    // Map the incompatible source object to proxy!
    var ret = (T) proxySpace.instances.get(obj);
    if (ret != null)
      return ret;

    var proxyType = proxySpace.types.get(objType.getName());
    if (proxyType == null) {
      final String fqn;
      final Class<?> targetType;
      {
        // Find type suitable for proxying!
        if (isAutoInstantiable(objType)) {
          fqn = objType.getName();
        } else if (targetTypeHint != null && targetTypeHint != Object.class
            && isAutoInstantiable(targetTypeHint)) {
          fqn = targetTypeHint.getName();
        } else {
          /*
           * HACK: This ugly block was added to work around the notorious type erasure of return
           * types of generic methods.
           *
           * TODO: See <https://github.com/raphw/byte-buddy/issues/1725> to implement a more robust
           * solution; in particular, this hint
           * (<https://github.com/raphw/byte-buddy/issues/1725#issuecomment-2464707817>):
           *
           * " Simply load a class using `TypeDescription.ForLoadedType.of(...)`. Then navigate the
           * hierarchy as you would with the reflection API where generic types are resolved
           * transparently. To resolve the return type of methods, use `MethodGraph.Compiler`. "
           */
          var t = objType;
          Class<?> altType = null;
          while (t != Object.class) {
            var altTypes = t.getInterfaces();
            if (altTypes.length > 0) {
              altType = altTypes[0];
              break;
            }

            t = t.getSuperclass();
          }
          if (altType == null)
            throw new ClassXCastException("""
                `%s` cannot be proxied (no-argument constructor missing and `targetTypeHint` \
                undefined)""".formatted(objType.getName()));

          fqn = altType.getName();
        }
        /*
         * NOTE: `fqn` may NOT exist in `targetLoader` context; in such case, `targetTypeHint`
         * provides the alternate target type. For example, an application may define the method
         * `move(Vehicle)`, while a plugin (loaded in its own class loader context) may define
         * `Bike` as a subclass of `Vehicle`: if the plugin calls `myMethod(..)` passing an instance
         * of `Bike`, such type will be invisible to the application; it will be `targetTypeHint` to
         * provide `Vehicle` as an alternate.
         */
        targetType = requireNonNullElse(type(fqn, targetLoader), targetTypeHint);
      }

      proxyType = proxySpace.types.computeIfAbsent(fqn,
          $typeKey -> {
            try {
              return new ByteBuddy()
                  .subclass(targetType, ConstructorStrategy.Default.NO_CONSTRUCTORS)
                  // Fields
                  .defineField("proxyBase", Object.class, Modifier.PUBLIC + Modifier.FINAL)
                  // Constructors
                  .defineConstructor(Visibility.PUBLIC)
                  .withParameters(Object.class)
                  .intercept(MethodCall.invoke(
                      (!targetType.isInterface() ? targetType : Object.class)
                          .getDeclaredConstructor())
                      .onSuper()
                      .andThen(FieldAccessor.ofField("proxyBase").setsArgumentAt(0)))
                  // Methods
                  .method(ElementMatchers.any())
                  .intercept(InvocationHandlerAdapter.of(new InvocationHandler() {
                    @Override
                    public @Nullable Object invoke(Object proxy, Method method, Object[] args)
                        throws Throwable {
                      // Retrieve the source object associated to this proxy instance!
                      var base = proxy.getClass().getDeclaredField("proxyBase").get(proxy);
                      var baseType = base.getClass();

                      /*
                       * Get the source method corresponding to the invoked proxy method!
                       *
                       * NOTE: (target) `method` is binary-incompatible with (source) `base`, so its
                       * argument types must be cross-cast to their base counterparts in order to
                       * find a matching method signature in `baseType`.
                       */
                      Class<?>[] baseParamTypes = xcastArray(method.getParameterTypes(), baseType,
                          null);
                      Method baseMethod = null;
                      try {
                        baseMethod = baseType.getMethod(method.getName(), baseParamTypes);
                      } catch (Exception ex) {
                        /*
                         * NOTE: No matching public method found, so we have to hack through the
                         * non-public interface, hoping for the best.
                         */
                        var type = baseType;
                        do {
                          try {
                            baseMethod = type.getDeclaredMethod(method.getName(), baseParamTypes);
                            break;
                          } catch (Exception ex1) {
                            // NOP
                          }
                        } while ((type = type.getSuperclass()) != null);
                        if (baseMethod == null)
                          throw runtime("Base method NOT FOUND", ex);

                        baseMethod.setAccessible(true);
                      }

                      /*
                       * Delegate the invocation to the source object!
                       *
                       * NOTE: Return value is cross-cast in turn, to ensure any binary-incompatible
                       * type is encapsulated into its own proxy.
                       */
                      Object[] baseArgs = xcastArray(args, baseType, baseParamTypes);
                      return xcast(baseMethod.invoke(base, baseArgs), targetType,
                          method.getReturnType());
                    }
                  }))
                  .make()
                  .load(targetType.getClassLoader())
                  /*
                   * TODO: Injection sometimes fails (for example, if debugging Jada on a JPMS
                   * project. Remove if unsolvable.
                   */
                  //.load(targetType.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
                  .getLoaded();
            } catch (Exception ex) {
              var b = new StringBuilder("Proxy type `").append(fqn).append("` creation FAILED");
              if (!fqn.equals(targetType.getName())) {
                b.append(" (targetType: ").append(targetType.getName()).append(")");
              }
              throw new ClassXCastException(b.toString(), ex);
            }
          });
    }

    try {
      /*
       * NOTE: `obj` MUST be wrapped inside the proxy as a strong reference, otherwise as a weak
       * reference it may get dropped amid execution.
       */
      proxySpace.instances.put(obj, ret = (T) proxyType.getConstructor(Object.class)
          .newInstance(obj));
    } catch (Exception ex) {
      var b = new StringBuilder("`").append(objType.getName())
          .append("` proxy instantiation FAILED");
      if (!objType.getName().equals(proxyType.getName())) {
        b.append(" (proxyType: ").append(proxyType.getName()).append(")");
      }
      throw new ClassXCastException(b.toString(), ex);
    }
    return ret;
  }

  /**
   * {@linkplain #xcast(Object, Object) Cross-casts} an object to the target {@linkplain ClassLoader
   * class loader}.
   *
   * @param <T>
   *          Target type (useful for final casting, but irrelevant for actual cross-casting).
   * @param objs
   *          Source objects.
   * @param classpathContext
   *          Object whose class loader must be used as target.
   * @param targetTypeHints
   *          Target cast types suggested for the respective item in {@code objs}. Useful whenever
   *          {@code objs} may be instances of subclasses of expected types, like parameter types in
   *          a target method (the assumption is that the target method shall work with the
   *          interface of the parameter type only, without casting to any of its subclasses, so the
   *          proxy can implement just that interface — if that's not the case, such subclasses must
   *          be added to the classpath visible to the target class loader).
   */
  @SuppressWarnings({ "ReferenceEquality", "unchecked" })
  private static <T> T @Nullable [] xcastArray(Object @Nullable [] objs, Object classpathContext,
      Class<?> @Nullable [] targetTypeHints) {
    if (objs == null || objs.length == 0)
      return (T[]) objs;

    requireNonNull(classpathContext, "`classpathContext`");

    T[] ret = null;
    for (int i = 0; i < objs.length; i++) {
      var obj = objs[i];
      var targetObj = (T) xcast(obj, classpathContext, targetTypeHints != null ? targetTypeHints[i]
          : null);
      if (ret != null) {
        ret[i] = targetObj;
      } else if (targetObj != obj) {
        ret = (T[]) Array.newInstance(xcast(objs.getClass().getComponentType(), classpathContext),
            objs.length);
        if (i > 0) {
          i = -1;
        } else {
          ret[i] = targetObj;
        }
      }
    }
    return ret != null ? ret : (T[]) objs;
  }

  private Objects() {
  }
}
