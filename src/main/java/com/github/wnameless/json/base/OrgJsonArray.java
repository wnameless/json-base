/*
 *
 * Copyright 2022 Wei-Ming Wu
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
import java.util.Objects;
import org.json.JSONArray;

/**
 * 
 * The org.json implementation of {@link JsonArrayCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class OrgJsonArray implements JsonArrayCore<OrgJsonValue> {

  private final JSONArray jsonArray;

  /**
   * Creates a {@link OrgJsonArray} that wraps given org.json {@link JSONArray}.
   * 
   * @param jsonArray a org.json {@link JSONArray}
   * @throws NullPointerException if given jsonArray is null
   */
  public OrgJsonArray(JSONArray jsonArray) {
    if (jsonArray == null) throw new NullPointerException();
    this.jsonArray = jsonArray;
  }

  @Override
  public void add(JsonSource jsonValue) {
    jsonArray.put(OrgJsonValue.toOrgJsonSource(jsonValue));
  }

  @Override
  public void set(int index, JsonSource jsonValue) {
    // JSONArray#put(int, Object) pads the array with nulls beyond its end: keep the bounds of the
    // other implementations
    Objects.checkIndex(index, jsonArray.length());
    jsonArray.put(index, OrgJsonValue.toOrgJsonSource(jsonValue));
  }

  @Override
  public OrgJsonValue remove(int index) {
    Objects.checkIndex(index, jsonArray.length());
    return new OrgJsonValue(jsonArray.remove(index));
  }

  @Override
  public OrgJsonValue get(int index) {
    Objects.checkIndex(index, jsonArray.length());
    return new OrgJsonValue(jsonArray.get(index));
  }

  @Override
  public int size() {
    return jsonArray.length();
  }

  @Override
  public Iterator<OrgJsonValue> iterator() {
    return new TransformIterator<Object, OrgJsonValue>(jsonArray.iterator(), OrgJsonValue::new);
  }

  @Override
  public boolean isObject() {
    return false;
  }

  @Override
  public boolean isArray() {
    return true;
  }

  @Override
  public boolean isString() {
    return false;
  }

  @Override
  public boolean isBoolean() {
    return false;
  }

  @Override
  public boolean isNumber() {
    return false;
  }

  @Override
  public boolean isNull() {
    return false;
  }

  @Override
  public String asString() {
    throw new UnsupportedOperationException();
  }

  @Override
  public boolean asBoolean() {
    throw new UnsupportedOperationException();
  }

  @Override
  public int asInt() {
    throw new UnsupportedOperationException();
  }

  @Override
  public long asLong() {
    throw new UnsupportedOperationException();
  }

  @Override
  public BigInteger asBigInteger() {
    throw new UnsupportedOperationException();
  }

  @Override
  public double asDouble() {
    throw new UnsupportedOperationException();
  }

  @Override
  public BigDecimal asBigDecimal() {
    throw new UnsupportedOperationException();
  }

  @Override
  public OrgJsonObject asObject() {
    throw new UnsupportedOperationException();
  }

  @Override
  public OrgJsonArray asArray() {
    return this;
  }

  @Override
  public OrgJsonValue asValue() {
    return new OrgJsonValue(jsonArray);
  }

  @Override
  public Object getSource() {
    return jsonArray;
  }

  @Override
  public String toJson() {
    return toString();
  }

  @Override
  public int hashCode() {
    return OrgJsonValue.similarHashCode(jsonArray);
  }

  @Override
  public boolean equals(Object o) {
    o = JsonValueUtils.unwrapUnmodifiable(o);
    if (this == o) return true;
    return o instanceof OrgJsonArray ja && jsonArray.similar(ja.jsonArray);
  }

  @Override
  public String toString() {
    return jsonArray.toString();
  }

}
