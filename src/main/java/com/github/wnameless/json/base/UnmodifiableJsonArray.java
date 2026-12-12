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
import java.util.Iterator;
import java.util.List;

/**
 * 
 * An unmodifiable view of a {@link JsonArrayBase}, made by
 * {@link JsonValueUtils#unmodifiableArray(JsonArrayBase)}. See {@link UnmodifiableJsonValue} for what a
 * view guarantees and how views compare.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class UnmodifiableJsonArray implements JsonArrayBase<UnmodifiableJsonValue> {

  final JsonArrayBase<?> jsonArray;

  UnmodifiableJsonArray(JsonArrayBase<?> jsonArray) {
    this.jsonArray = jsonArray;
  }

  @Override
  public UnmodifiableJsonValue get(int index) {
    return JsonValueUtils.unmodifiableValue(jsonArray.get(index));
  }

  @Override
  public int size() {
    return jsonArray.size();
  }

  @Override
  public boolean isEmpty() {
    return jsonArray.isEmpty();
  }

  @Override
  public Iterator<UnmodifiableJsonValue> iterator() {
    return elements(jsonArray);
  }

  private static <JVB extends JsonValueBase<JVB>> Iterator<UnmodifiableJsonValue> elements(
      JsonArrayBase<JVB> jsonArray) {
    return new TransformIterator<JVB, UnmodifiableJsonValue>(jsonArray.iterator(),
        JsonValueUtils::unmodifiableValue);
  }

  @Override
  public List<Object> toList() {
    return jsonArray.toList();
  }

  @Override
  public boolean isObject() {
    return jsonArray.isObject();
  }

  @Override
  public boolean isArray() {
    return jsonArray.isArray();
  }

  @Override
  public boolean isString() {
    return jsonArray.isString();
  }

  @Override
  public boolean isBoolean() {
    return jsonArray.isBoolean();
  }

  @Override
  public boolean isNumber() {
    return jsonArray.isNumber();
  }

  @Override
  public boolean isNull() {
    return jsonArray.isNull();
  }

  @Override
  public String asString() {
    return jsonArray.asString();
  }

  @Override
  public boolean asBoolean() {
    return jsonArray.asBoolean();
  }

  @Override
  public int asInt() {
    return jsonArray.asInt();
  }

  @Override
  public long asLong() {
    return jsonArray.asLong();
  }

  @Override
  public BigInteger asBigInteger() {
    return jsonArray.asBigInteger();
  }

  @Override
  public double asDouble() {
    return jsonArray.asDouble();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return jsonArray.asBigDecimal();
  }

  @Override
  public Number asNumber() {
    return jsonArray.asNumber();
  }

  @Override
  public Object asNull() {
    return jsonArray.asNull();
  }

  @Override
  public UnmodifiableJsonObject asObject() {
    return JsonValueUtils.unmodifiableObject(jsonArray.asObject());
  }

  @Override
  public UnmodifiableJsonArray asArray() {
    return this;
  }

  @Override
  public UnmodifiableJsonValue asValue() {
    return JsonValueUtils.unmodifiableValue(jsonArray.asValue());
  }

  @Override
  public String toJson() {
    return jsonArray.toJson();
  }

  @Override
  public int hashCode() {
    return jsonArray.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    return jsonArray.equals(JsonValueUtils.unwrapUnmodifiable(o));
  }

  @Override
  public String toString() {
    return jsonArray.toString();
  }

}
