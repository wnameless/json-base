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
import java.util.Objects;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 
 * The Jackson implementation of {@link JsonValueCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JacksonJsonValue implements JsonValueCore<JacksonJsonValue> {

  private final JsonNode jsonValue;
  private final ObjectMapper mapper;

  /**
   * Creates a {@link JacksonJsonValue} which writes JSON by {@link JsonNode#toString()}.
   * 
   * @param jsonValue a {@link JsonNode}
   */
  public JacksonJsonValue(JsonNode jsonValue) {
    this(jsonValue, null);
  }

  /**
   * Creates a {@link JacksonJsonValue} which writes JSON by given {@link ObjectMapper}. All values
   * derived from it (by {@link #asObject()}, {@link #asArray()}, etc.) use the same
   * {@link ObjectMapper}.
   * 
   * @param jsonValue a {@link JsonNode}
   * @param mapper an {@link ObjectMapper} used by {@link #toJson()} and {@link #toString()}, or
   *        null to use {@link JsonNode#toString()}
   */
  public JacksonJsonValue(JsonNode jsonValue, ObjectMapper mapper) {
    if (jsonValue == null) throw new NullPointerException();
    this.jsonValue = jsonValue;
    this.mapper = mapper;
  }

  static String write(JsonNode node, ObjectMapper mapper) {
    if (mapper == null) return node.toString();
    try {
      return mapper.writeValueAsString(node);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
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
    return jsonValue.isTextual() || jsonValue.isBinary();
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
  public JacksonJsonObject asObject() {
    return new JacksonJsonObject((ObjectNode) jsonValue, mapper);
  }

  @Override
  public JacksonJsonArray asArray() {
    return new JacksonJsonArray((ArrayNode) jsonValue, mapper);
  }

  @Override
  public JacksonJsonValue asValue() {
    return this;
  }

  @Override
  public String asString() {
    return jsonValue.asText();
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
    return jsonValue.bigIntegerValue();
  }

  @Override
  public double asDouble() {
    return jsonValue.asDouble();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return jsonValue.decimalValue();
  }

  /**
   * {@inheritDoc}<br>
   * <br>
   * A non-finite double or float (e.g. {@code 1e400}, which Jackson parses as Infinity by default)
   * is returned as {@link Double#POSITIVE_INFINITY}, {@link Double#NEGATIVE_INFINITY} or
   * {@link Double#NaN}, because it cannot be converted to {@link BigDecimal}. Parse floats with
   * {@code DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS} to keep such numbers exact.
   */
  @Override
  public Number asNumber() {
    if ((jsonValue.isDouble() || jsonValue.isFloat())
        && !Double.isFinite(jsonValue.doubleValue())) {
      return jsonValue.doubleValue();
    }
    return JsonValueUtils.toJavaNumber(asBigDecimal());
  }

  @Override
  public int hashCode() {
    return jsonValue.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    return o instanceof JacksonJsonValue jv && Objects.equals(jsonValue, jv.jsonValue);
  }

  @Override
  public String toString() {
    return write(jsonValue, mapper);
  }

  @Override
  public String toJson() {
    return toString();
  }

  @Override
  public JsonNode getSource() {
    return jsonValue;
  }

}
