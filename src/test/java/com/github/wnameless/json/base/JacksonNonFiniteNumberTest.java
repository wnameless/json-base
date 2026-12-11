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

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Jackson parses out-of-range floats (e.g. {@code 1e400}) as non-finite doubles, which cannot be
 * converted to BigDecimal. {@code asNumber}, {@code toMap} and {@code toList} must return them as
 * Double instead of throwing.
 */
public class JacksonNonFiniteNumberTest {

  static final String JSON = "{\"pos\":1e400,\"neg\":-1e400,\"tiny\":1e-400,\"d\":45.67,"
      + "\"i\":123,\"arr\":[1e400,-1e400]}";

  static void assertNonFiniteMap(Map<String, Object> map) {
    assertEquals(Double.valueOf(Double.POSITIVE_INFINITY), map.get("pos"));
    assertEquals(Double.valueOf(Double.NEGATIVE_INFINITY), map.get("neg"));
    assertEquals(Double.valueOf(0.0), map.get("tiny"));
    assertEquals(Double.valueOf(45.67), map.get("d"));
    assertEquals(Integer.valueOf(123), map.get("i"));
    assertEquals(List.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY), map.get("arr"));
  }

  // Jackson 3

  @Test
  public void testJackson3ToMapAndToList() {
    Jackson3JsonValue value = new Jackson3JsonCore().parse(JSON);
    assertNonFiniteMap(value.asObject().toMap());
    assertEquals(List.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY),
        value.asObject().get("arr").asArray().toList());
  }

  @Test
  public void testJackson3AsNumber() {
    tools.jackson.databind.node.JsonNodeFactory f =
        tools.jackson.databind.node.JsonNodeFactory.instance;
    assertEquals(Double.POSITIVE_INFINITY,
        new Jackson3JsonValue(f.numberNode(Double.POSITIVE_INFINITY)).asNumber());
    assertEquals(Double.NaN, new Jackson3JsonValue(f.numberNode(Double.NaN)).asNumber());
    assertEquals(Double.NEGATIVE_INFINITY,
        new Jackson3JsonValue(f.numberNode(Float.NEGATIVE_INFINITY)).asNumber());
    assertEquals(1.5, new Jackson3JsonValue(f.numberNode(1.5f)).asNumber());
    assertEquals(1.5, new Jackson3JsonValue(f.numberNode(1.5)).asNumber());
    assertEquals(7, new Jackson3JsonValue(f.numberNode(7)).asNumber());
  }

  @Test
  public void testJackson3NaNLiteral() {
    Jackson3JsonCore core = new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
        .enable(tools.jackson.core.json.JsonReadFeature.ALLOW_NON_NUMERIC_NUMBERS).build());
    assertEquals(Double.NaN, core.parse("{\"a\":NaN}").asObject().toMap().get("a"));
  }

  @Test
  public void testJackson3BigDecimalFloatsStayExact() {
    Jackson3JsonCore core = new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
        .enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build());
    assertEquals(BigInteger.TEN.pow(400), core.parse("{\"a\":1e400}").asObject().toMap().get("a"));
  }

  // Jackson 2

  @Test
  public void testJacksonToMapAndToList() {
    JacksonJsonValue value = new JacksonJsonCore().parse(JSON);
    assertNonFiniteMap(value.asObject().toMap());
    assertEquals(List.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY),
        value.asObject().get("arr").asArray().toList());
  }

  @Test
  public void testJacksonAsNumber() {
    com.fasterxml.jackson.databind.node.JsonNodeFactory f =
        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
    assertEquals(Double.POSITIVE_INFINITY,
        new JacksonJsonValue(f.numberNode(Double.POSITIVE_INFINITY)).asNumber());
    assertEquals(Double.NaN, new JacksonJsonValue(f.numberNode(Double.NaN)).asNumber());
    assertEquals(Double.NEGATIVE_INFINITY,
        new JacksonJsonValue(f.numberNode(Float.NEGATIVE_INFINITY)).asNumber());
    assertEquals(1.5, new JacksonJsonValue(f.numberNode(1.5f)).asNumber());
    assertEquals(1.5, new JacksonJsonValue(f.numberNode(1.5)).asNumber());
    assertEquals(7, new JacksonJsonValue(f.numberNode(7)).asNumber());
  }

  @Test
  public void testJacksonNaNLiteral() {
    JacksonJsonCore core = new JacksonJsonCore(com.fasterxml.jackson.databind.json.JsonMapper
        .builder().enable(com.fasterxml.jackson.core.json.JsonReadFeature.ALLOW_NON_NUMERIC_NUMBERS)
        .build());
    assertEquals(Double.NaN, core.parse("{\"a\":NaN}").asObject().toMap().get("a"));
  }

  @Test
  public void testJacksonBigDecimalFloatsStayExact() {
    JacksonJsonCore core = new JacksonJsonCore(new com.fasterxml.jackson.databind.ObjectMapper()
        .enable(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS));
    assertEquals(BigInteger.TEN.pow(400), core.parse("{\"a\":1e400}").asObject().toMap().get("a"));
  }

}
