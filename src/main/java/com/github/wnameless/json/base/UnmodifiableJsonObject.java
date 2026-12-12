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
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;

/**
 * 
 * An unmodifiable view of a {@link JsonObjectBase}, made by
 * {@link JsonValueUtils#unmodifiableObject(JsonObjectBase)}. See {@link UnmodifiableJsonValue} for what a
 * view guarantees and how views compare.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class UnmodifiableJsonObject implements JsonObjectBase<UnmodifiableJsonValue> {

  final JsonObjectBase<?> jsonObject;

  UnmodifiableJsonObject(JsonObjectBase<?> jsonObject) {
    this.jsonObject = jsonObject;
  }

  @Override
  public boolean contains(String name) {
    return jsonObject.contains(name);
  }

  @Override
  public UnmodifiableJsonValue get(String name) {
    JsonValueBase<?> member = jsonObject.get(name);
    return member == null ? null : JsonValueUtils.unmodifiableValue(member);
  }

  @Override
  public int size() {
    return jsonObject.size();
  }

  @Override
  public boolean isEmpty() {
    return jsonObject.isEmpty();
  }

  @Override
  public Iterator<String> names() {
    return new TransformIterator<String, String>(jsonObject.names(), name -> name);
  }

  @Override
  public Iterator<Entry<String, UnmodifiableJsonValue>> iterator() {
    return entries(jsonObject);
  }

  private static <JVB extends JsonValueBase<JVB>> Iterator<Entry<String, UnmodifiableJsonValue>>
      entries(JsonObjectBase<JVB> jsonObject) {
    return new TransformIterator<Entry<String, JVB>, Entry<String, UnmodifiableJsonValue>>(
        jsonObject.iterator(), member -> new SimpleImmutableEntry<>(member.getKey(),
            JsonValueUtils.unmodifiableValue(member.getValue())));
  }

  @Override
  public Map<String, Object> toMap() {
    return jsonObject.toMap();
  }

  @Override
  public boolean isObject() {
    return jsonObject.isObject();
  }

  @Override
  public boolean isArray() {
    return jsonObject.isArray();
  }

  @Override
  public boolean isString() {
    return jsonObject.isString();
  }

  @Override
  public boolean isBoolean() {
    return jsonObject.isBoolean();
  }

  @Override
  public boolean isNumber() {
    return jsonObject.isNumber();
  }

  @Override
  public boolean isNull() {
    return jsonObject.isNull();
  }

  @Override
  public String asString() {
    return jsonObject.asString();
  }

  @Override
  public boolean asBoolean() {
    return jsonObject.asBoolean();
  }

  @Override
  public int asInt() {
    return jsonObject.asInt();
  }

  @Override
  public long asLong() {
    return jsonObject.asLong();
  }

  @Override
  public BigInteger asBigInteger() {
    return jsonObject.asBigInteger();
  }

  @Override
  public double asDouble() {
    return jsonObject.asDouble();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return jsonObject.asBigDecimal();
  }

  @Override
  public Number asNumber() {
    return jsonObject.asNumber();
  }

  @Override
  public Object asNull() {
    return jsonObject.asNull();
  }

  @Override
  public UnmodifiableJsonObject asObject() {
    return this;
  }

  @Override
  public UnmodifiableJsonArray asArray() {
    return JsonValueUtils.unmodifiableArray(jsonObject.asArray());
  }

  @Override
  public UnmodifiableJsonValue asValue() {
    return JsonValueUtils.unmodifiableValue(jsonObject.asValue());
  }

  @Override
  public String toJson() {
    return jsonObject.toJson();
  }

  @Override
  public int hashCode() {
    return jsonObject.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    return jsonObject.equals(JsonValueUtils.unwrapUnmodifiable(o));
  }

  @Override
  public String toString() {
    return jsonObject.toString();
  }

}
