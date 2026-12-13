/*
 *
 * Copyright 2020 Wei-Ming Wu
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 *
 */
package com.github.wnameless.json.base;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 
 * {@link JsonValueUtils} provides convenient methods to generate Java objects from any JSON wrapper
 * in this library, and to make unmodifiable views of them.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JsonValueUtils {

  private JsonValueUtils() {}

  /**
   * The largest exponent {@link #toJavaNumber(BigDecimal)} expands into a {@link BigInteger}. At
   * 1,000 the expansion costs no more than converting an ordinary number, and such an integer is no
   * longer than the longest number Jackson reads by default (StreamReadConstraints maxNumberLength).
   * Not configurable: a larger exponent only changes the type to {@link BigDecimal}, not the value.
   */
  static final int MAX_BIG_INTEGER_SCALE = 1_000;

  /**
   * Creates a Java {@link Object} from given {@link JsonValueBase}.
   * 
   * @param jsonValue a {@link JsonValueBase}
   * @return an {@link Object} corresponds to JSON value
   * @throws IllegalStateException if given {@link JsonValueBase} is not represented as any JSON
   *         value
   */
  public static Object toObject(JsonValueBase<?> jsonValue) {
    if (jsonValue.isNull()) return jsonValue.asNull();
    if (jsonValue.isBoolean()) return jsonValue.asBoolean();
    if (jsonValue.isString()) return jsonValue.asString();
    if (jsonValue.isNumber()) return jsonValue.asNumber();
    if (jsonValue.isArray()) return toList(jsonValue.asArray());
    if (jsonValue.isObject()) return toMap(jsonValue.asObject());
    throw new IllegalStateException();
  }

  /**
   * Creates a {@link Number} by given {@link BigDecimal} from {@link Integer}, {@link Long},
   * {@link BigInteger}, {@link Double} and {@link BigDecimal} based on the size and scale of
   * numeric.<br>
   * <br>
   * An integer whose exponent adds more than 1,000 zeros, such as {@code 1e1001}, is returned as the
   * given {@link BigDecimal} instead of a {@link BigInteger}: the value is the same, but expanding it
   * would take time and memory out of all proportion to its few characters of JSON
   * ({@code 1e100000000} took over 20 seconds).
   * 
   * @param bd a {@link BigDecimal}
   * @return a {@link Number}
   */
  public static Number toJavaNumber(BigDecimal bd) {
    // Checked first: on JDK 17, intValue and longValue expand the number too
    if (bd.scale() < -MAX_BIG_INTEGER_SCALE) return bd;
    if (BigDecimal.valueOf(bd.intValue()).equals(bd)) {
      return bd.intValue();
    }
    if (BigDecimal.valueOf(bd.longValue()).equals(bd)) {
      return bd.longValue();
    }
    if (bd.scale() <= 0) {
      return bd.toBigInteger();
    }
    BigDecimal doubleBD = new BigDecimal(String.valueOf(bd.doubleValue()));
    if (doubleBD.compareTo(bd) == 0) {
      if (doubleBD.scale() == bd.scale()) {
        return bd.doubleValue();
      }
    }
    return bd;
  }

  /**
   * Creates a {@link List} by given {@link JsonArrayBase}.
   * 
   * @param jsonArray a {@link JsonArrayBase}
   * @return a {@link List}
   */
  public static List<Object> toList(JsonArrayBase<?> jsonArray) {
    List<Object> list = new ArrayList<>();
    for (JsonValueBase<?> val : jsonArray) {
      list.add(toObject(val));
    }
    return list;
  }

  /**
   * Creates a {@link Map} by given {@link JsonObjectBase}.
   * 
   * @param jsonObject a {@link JsonObjectBase}
   * @return a {@link Map}
   */
  public static Map<String, Object> toMap(JsonObjectBase<?> jsonObject) {
    Map<String, Object> map = new LinkedHashMap<>();
    Iterator<String> names = jsonObject.names();
    while (names.hasNext()) {
      String name = names.next();
      JsonValueBase<?> val = jsonObject.get(name);
      map.put(name, toObject(val));
    }
    return map;
  }

  /**
   * Returns an unmodifiable view of given {@link JsonValueBase}: nothing can be changed through the
   * view or through any value it hands out, but changes made through the given value show in it.
   * See {@link UnmodifiableJsonValue}.<br>
   * <br>
   * The view wraps {@link JsonValueBase#asValue()} of the given value, so a view of an object or
   * array compares as the value wrapper of it: the implementations' value and object (or array)
   * wrappers of one JSON object are not equal, and neither are their views.
   * 
   * @param jsonValue a {@link JsonValueBase}
   * @return an {@link UnmodifiableJsonValue}, or the given value if it is one already
   * @throws NullPointerException if given jsonValue is null
   */
  public static UnmodifiableJsonValue unmodifiableValue(JsonValueBase<?> jsonValue) {
    if (jsonValue instanceof UnmodifiableJsonValue view) return view;
    JsonValueBase<?> value =
        (JsonValueBase<?>) unwrapUnmodifiable(Objects.requireNonNull(jsonValue));
    return new UnmodifiableJsonValue(value.asValue());
  }

  /**
   * Returns an unmodifiable view of given {@link JsonObjectBase}: nothing can be changed through the
   * view or through any value it hands out, but changes made through the given object show in it.
   * See {@link UnmodifiableJsonValue}.
   * 
   * @param jsonObject a {@link JsonObjectBase}
   * @return an {@link UnmodifiableJsonObject}, or the given object if it is one already
   * @throws NullPointerException if given jsonObject is null
   */
  public static UnmodifiableJsonObject unmodifiableObject(JsonObjectBase<?> jsonObject) {
    if (jsonObject instanceof UnmodifiableJsonObject view) return view;
    return new UnmodifiableJsonObject(Objects.requireNonNull(jsonObject));
  }

  /**
   * Returns an unmodifiable view of given {@link JsonArrayBase}: nothing can be changed through the
   * view or through any value it hands out, but changes made through the given array show in it.
   * See {@link UnmodifiableJsonValue}.
   * 
   * @param jsonArray a {@link JsonArrayBase}
   * @return an {@link UnmodifiableJsonArray}, or the given array if it is one already
   * @throws NullPointerException if given jsonArray is null
   */
  public static UnmodifiableJsonArray unmodifiableArray(JsonArrayBase<?> jsonArray) {
    if (jsonArray instanceof UnmodifiableJsonArray view) return view;
    return new UnmodifiableJsonArray(Objects.requireNonNull(jsonArray));
  }

  /**
   * Checks if given object is an unmodifiable view: an {@link UnmodifiableJsonValue},
   * {@link UnmodifiableJsonObject} or {@link UnmodifiableJsonArray}.<br>
   * <br>
   * Among many {@link JsonValueBase} values, it tells the views apart without a cast or a change
   * that fails. A value that is not a view may still be read-only: only a {@link JsonValueCore}
   * can be changed. It also keeps {@code equals} of another implementation symmetric with views,
   * by letting the view decide, which needs no access to the value the view wraps:
   * 
   * <pre>{@code
   * public boolean equals(Object o) {
   *   if (JsonValueUtils.isUnmodifiable(o)) return o.equals(this);
   *   ...
   * }
   * }</pre>
   * 
   * @param o any object, or null
   * @return true if given object is an unmodifiable view, false otherwise
   */
  public static boolean isUnmodifiable(Object o) {
    return o instanceof UnmodifiableJsonValue || o instanceof UnmodifiableJsonObject
        || o instanceof UnmodifiableJsonArray;
  }

  /**
   * Returns the value an unmodifiable view wraps, or the given object if it is not a view. The
   * implementations unwrap the other side in equals, so that they and the views compare both ways.
   * Package-private: handing the wrapped value out would defeat the views.
   */
  static Object unwrapUnmodifiable(Object o) {
    if (o instanceof UnmodifiableJsonValue view) return view.jsonValue;
    if (o instanceof UnmodifiableJsonObject view) return view.jsonObject;
    if (o instanceof UnmodifiableJsonArray view) return view.jsonArray;
    return o;
  }

}
