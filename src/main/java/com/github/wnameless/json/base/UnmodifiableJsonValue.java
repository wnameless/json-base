/*
 *
 * Copyright 2026 Wei-Ming Wu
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

/**
 * 
 * An unmodifiable view of a {@link JsonValueBase}, made by
 * {@link JsonValueUtils#unmodifiableValue(JsonValueBase)}.<br>
 * <br>
 * Like {@link java.util.Collections#unmodifiableList(java.util.List)}, it is a view, not a copy:
 * nothing can be changed through it or through any value it hands out, but changes made through
 * the wrapped value show in it. It does not give access to the wrapped value or to its
 * {@link JsonSource#getSource() source}. It is safe to read from several threads at once whenever
 * the wrapped value is.<br>
 * <br>
 * An unmodifiable view is equal to another value when the value it wraps is: views and the values
 * they wrap compare by the rules of the wrapped implementation, so only values of the same JSON
 * library can be equal. The implementations in this library compare with views in both
 * directions. Another implementation of {@link JsonValueBase} does so if its {@code equals} lets a
 * view decide, which needs no access to the wrapped value:
 * 
 * <pre>{@code
 * public boolean equals(Object o) {
 *   if (JsonValueUtils.isUnmodifiable(o)) return o.equals(this);
 *   ...
 * }
 * }</pre>
 * 
 * @author Wei-Ming Wu
 *
 */
public final class UnmodifiableJsonValue implements JsonValueBase<UnmodifiableJsonValue> {

  final JsonValueBase<?> jsonValue;

  UnmodifiableJsonValue(JsonValueBase<?> jsonValue) {
    this.jsonValue = jsonValue;
  }

  @Override
  public boolean isObject() {
    return jsonValue.isObject();
  }

  @Override
  public boolean isArray() {
    return jsonValue.isArray();
  }

  @Override
  public boolean isString() {
    return jsonValue.isString();
  }

  @Override
  public boolean isBoolean() {
    return jsonValue.isBoolean();
  }

  @Override
  public boolean isNumber() {
    return jsonValue.isNumber();
  }

  @Override
  public boolean isNull() {
    return jsonValue.isNull();
  }

  @Override
  public String asString() {
    return jsonValue.asString();
  }

  @Override
  public boolean asBoolean() {
    return jsonValue.asBoolean();
  }

  @Override
  public int asInt() {
    return jsonValue.asInt();
  }

  @Override
  public long asLong() {
    return jsonValue.asLong();
  }

  @Override
  public BigInteger asBigInteger() {
    return jsonValue.asBigInteger();
  }

  @Override
  public double asDouble() {
    return jsonValue.asDouble();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return jsonValue.asBigDecimal();
  }

  @Override
  public Number asNumber() {
    return jsonValue.asNumber();
  }

  @Override
  public Object asNull() {
    return jsonValue.asNull();
  }

  @Override
  public UnmodifiableJsonObject asObject() {
    return JsonValueUtils.unmodifiableObject(jsonValue.asObject());
  }

  @Override
  public UnmodifiableJsonArray asArray() {
    return JsonValueUtils.unmodifiableArray(jsonValue.asArray());
  }

  @Override
  public UnmodifiableJsonValue asValue() {
    return this;
  }

  @Override
  public String toJson() {
    return jsonValue.toJson();
  }

  @Override
  public int hashCode() {
    return jsonValue.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    return jsonValue.equals(JsonValueUtils.unwrapUnmodifiable(o));
  }

  @Override
  public String toString() {
    return jsonValue.toString();
  }

}
