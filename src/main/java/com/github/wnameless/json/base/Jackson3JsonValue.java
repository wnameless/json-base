/*
 *
 * Copyright 2025 Wei-Ming Wu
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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 
 * The Jackson 3 implementation of {@link JsonValueCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class Jackson3JsonValue implements JsonValueCore<Jackson3JsonValue> {

  private final JsonNode jsonValue;
  private final ObjectMapper mapper;

  /**
   * Creates a {@link Jackson3JsonValue} which writes JSON by {@link JsonNode#toString()}.
   * 
   * @param jsonValue a {@link JsonNode}
   */
  public Jackson3JsonValue(JsonNode jsonValue) {
    this(jsonValue, null);
  }

  /**
   * Creates a {@link Jackson3JsonValue} which writes JSON by given {@link ObjectMapper}. All values
   * derived from it (by {@link #asObject()}, {@link #asArray()}, etc.) use the same
   * {@link ObjectMapper}.
   * 
   * @param jsonValue a {@link JsonNode}
   * @param mapper an {@link ObjectMapper} used by {@link #toJson()} and {@link #toString()}, or
   *        null to use {@link JsonNode#toString()}
   */
  public Jackson3JsonValue(JsonNode jsonValue, ObjectMapper mapper) {
    if (jsonValue == null) throw new NullPointerException();
    this.jsonValue = jsonValue;
    this.mapper = mapper;
  }

  static String write(JsonNode node, ObjectMapper mapper) {
    if (mapper == null) return node.toString();
    return mapper.writeValueAsString(node);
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
    return jsonValue.isString() || jsonValue.isBinary() || jsonValue.isEmbeddedValue();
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
  public Jackson3JsonObject asObject() {
    return new Jackson3JsonObject((ObjectNode) jsonValue, mapper);
  }

  @Override
  public Jackson3JsonArray asArray() {
    return new Jackson3JsonArray((ArrayNode) jsonValue, mapper);
  }

  @Override
  public Jackson3JsonValue asValue() {
    return this;
  }

  @Override
  public String asString() {
    if (jsonValue.isEmbeddedValue()) {
      return new String(Base64.getEncoder().encode(jsonValue.binaryValue()),
          StandardCharsets.UTF_8);
    }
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
    return o instanceof Jackson3JsonValue jv && Objects.equals(jsonValue, jv.jsonValue);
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
