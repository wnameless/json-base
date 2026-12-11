/*
 *
 * Copyright 2019 Wei-Ming Wu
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

/**
 * 
 * The Jackson implementation of {@link JsonArrayCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JacksonJsonArray implements JsonArrayCore<JacksonJsonValue> {

  private final ArrayNode jsonArray;
  private final ObjectMapper mapper;

  /**
   * Creates a {@link JacksonJsonArray} which writes JSON by {@link ArrayNode#toString()}.
   * 
   * @param jsonArray an {@link ArrayNode}
   */
  public JacksonJsonArray(ArrayNode jsonArray) {
    this(jsonArray, null);
  }

  /**
   * Creates a {@link JacksonJsonArray} which writes JSON by given {@link ObjectMapper}. All values
   * derived from it use the same {@link ObjectMapper}.
   * 
   * @param jsonArray an {@link ArrayNode}
   * @param mapper an {@link ObjectMapper} used by {@link #toJson()} and {@link #toString()}, or
   *        null to use {@link ArrayNode#toString()}
   */
  public JacksonJsonArray(ArrayNode jsonArray, ObjectMapper mapper) {
    if (jsonArray == null) throw new NullPointerException();
    this.jsonArray = jsonArray;
    this.mapper = mapper;
  }

  @Override
  public void add(JsonSource jsonValue) {
    jsonArray.add((JsonNode) jsonValue.getSource());
  }

  @Override
  public void set(int index, JsonSource jsonValue) {
    jsonArray.set(index, (JsonNode) jsonValue.getSource());
  }

  @Override
  public JacksonJsonValue remove(int index) {
    return new JacksonJsonValue(jsonArray.remove(index), mapper);
  }

  @Override
  public JacksonJsonValue get(int index) {
    return new JacksonJsonValue(jsonArray.get(index), mapper);
  }

  @Override
  public int size() {
    return jsonArray.size();
  }

  @Override
  public Iterator<JacksonJsonValue> iterator() {
    return new TransformIterator<JsonNode, JacksonJsonValue>(jsonArray.iterator(),
        node -> new JacksonJsonValue(node, mapper));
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
  public JacksonJsonObject asObject() {
    throw new UnsupportedOperationException();
  }

  @Override
  public JacksonJsonArray asArray() {
    return this;
  }

  @Override
  public JacksonJsonValue asValue() {
    return new JacksonJsonValue(jsonArray, mapper);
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
    return jsonArray.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    return o instanceof JacksonJsonArray ja && Objects.equals(jsonArray, ja.jsonArray);
  }

  @Override
  public String toString() {
    return JacksonJsonValue.write(jsonArray, mapper);
  }

}
