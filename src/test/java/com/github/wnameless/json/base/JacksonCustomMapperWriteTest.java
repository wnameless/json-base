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
import java.io.IOException;
import java.io.StringReader;
import java.util.Map.Entry;
import org.junit.jupiter.api.Test;

/**
 * Values created by a Jackson core built with a custom mapper must be written by that mapper, not
 * by the static default one behind {@code JsonNode#toString()}.
 */
public class JacksonCustomMapperWriteTest {

  // Above Jackson 3's default write nesting limit (500) and Jackson 2's (1000)
  static final int DEPTH = 1100;

  static String deepArray(int depth) {
    return "[".repeat(depth) + "]".repeat(depth);
  }

  static String deepObject(int depth) {
    return "{\"a\":".repeat(depth) + "{}" + "}".repeat(depth);
  }

  static final String SAMPLE =
      "{\"str\":\"te\\\"x<t>\\u00e9\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123,1.0E10],\"bool\":true,\"nil\":null,\"obj\":{\"z\":1,\"a\":[]},\"arr\":[{},[],\"\"]}";

  // Jackson 3

  static tools.jackson.databind.ObjectMapper jackson3Mapper(int maxDepth) {
    tools.jackson.core.json.JsonFactory factory = tools.jackson.core.json.JsonFactory.builder()
        .streamReadConstraints(
            tools.jackson.core.StreamReadConstraints.builder().maxNestingDepth(maxDepth).build())
        .streamWriteConstraints(
            tools.jackson.core.StreamWriteConstraints.builder().maxNestingDepth(maxDepth).build())
        .build();
    return tools.jackson.databind.json.JsonMapper.builder(factory).build();
  }

  static Jackson3JsonCore jackson3Core() {
    return new Jackson3JsonCore(jackson3Mapper(Integer.MAX_VALUE));
  }

  @Test
  public void testJackson3ParsedValueWritesDeepArray() throws IOException {
    String json = deepArray(DEPTH);
    assertEquals(json, jackson3Core().parse(json).toJson());
    assertEquals(json, jackson3Core().parse(json).toString());
    assertEquals(json, jackson3Core().parse(new StringReader(json)).toJson());
  }

  @Test
  public void testJackson3DerivedArrayValuesWriteDeep() {
    Jackson3JsonValue value = jackson3Core().parse(deepArray(DEPTH));
    String child = deepArray(DEPTH - 1);

    Jackson3JsonArray array = value.asArray();
    assertEquals(deepArray(DEPTH), array.toJson());
    assertEquals(deepArray(DEPTH), array.toString());
    assertEquals(deepArray(DEPTH), array.asValue().toJson());
    assertEquals(child, array.get(0).toJson());
    assertEquals(child, array.iterator().next().toJson());
    assertEquals(child, array.get(0).asArray().toJson());
    assertEquals(child, array.remove(0).toJson());
  }

  @Test
  public void testJackson3DerivedObjectValuesWriteDeep() {
    Jackson3JsonValue value = jackson3Core().parse(deepObject(DEPTH));
    String child = deepObject(DEPTH - 1);

    Jackson3JsonObject object = value.asObject();
    assertEquals(deepObject(DEPTH), object.toJson());
    assertEquals(deepObject(DEPTH), object.toString());
    assertEquals(deepObject(DEPTH), object.asValue().toJson());
    assertEquals(child, object.get("a").toJson());
    Entry<String, Jackson3JsonValue> entry = object.iterator().next();
    assertEquals(child, entry.getValue().toJson());
    assertEquals(child, object.get("a").asObject().toJson());
  }

  @Test
  public void testJackson3OtherWriteSettingsHonored() {
    Jackson3JsonCore core = new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
        .enable(tools.jackson.databind.SerializationFeature.INDENT_OUTPUT).build());
    String json = core.parse("{\"a\":[1]}").toJson();
    assertTrue(json.contains("\n"), json);
    assertEquals(json, core.parse("{\"a\":[1]}").asObject().toJson());
  }

  @Test
  public void testJackson3DefaultCoreOutputUnchanged() {
    tools.jackson.databind.JsonNode node =
        new tools.jackson.databind.ObjectMapper().readTree(SAMPLE);
    Jackson3JsonValue value = new Jackson3JsonCore().parse(SAMPLE);
    assertEquals(node.toString(), value.toJson());
    assertEquals(node.toString(), value.toString());
    assertEquals(node.toString(), value.asObject().toJson());
    assertEquals(node.get("obj").toString(), value.asObject().get("obj").toJson());
    assertEquals(node.get("arr").toString(), value.asObject().get("arr").asArray().toJson());
  }

  @Test
  public void testJackson3ConstructorsWithMapper() {
    tools.jackson.databind.ObjectMapper mapper = jackson3Mapper(Integer.MAX_VALUE);
    tools.jackson.databind.JsonNode arrayNode = mapper.readTree(deepArray(DEPTH));
    tools.jackson.databind.JsonNode objectNode = mapper.readTree(deepObject(DEPTH));

    assertEquals(deepArray(DEPTH), new Jackson3JsonValue(arrayNode, mapper).toJson());
    assertEquals(deepArray(DEPTH),
        new Jackson3JsonArray((tools.jackson.databind.node.ArrayNode) arrayNode, mapper).toJson());
    assertEquals(deepObject(DEPTH),
        new Jackson3JsonObject((tools.jackson.databind.node.ObjectNode) objectNode, mapper)
            .toJson());

    // A null mapper falls back to JsonNode#toString()
    tools.jackson.databind.JsonNode small = mapper.readTree(SAMPLE);
    assertEquals(small.toString(), new Jackson3JsonValue(small, null).toJson());
    assertEquals(small.toString(),
        new Jackson3JsonObject((tools.jackson.databind.node.ObjectNode) small, null).toJson());
    assertEquals(small.get("arr").toString(),
        new Jackson3JsonArray((tools.jackson.databind.node.ArrayNode) small.get("arr"), null)
            .toJson());

    assertThrows(NullPointerException.class, () -> new Jackson3JsonValue(null, mapper));
    assertThrows(NullPointerException.class, () -> new Jackson3JsonObject(null, mapper));
    assertThrows(NullPointerException.class, () -> new Jackson3JsonArray(null, mapper));
  }

  @Test
  public void testJackson3EqualityIgnoresMapper() {
    Jackson3JsonValue custom = jackson3Core().parse(SAMPLE);
    Jackson3JsonValue plain = new Jackson3JsonCore().parse(SAMPLE);
    assertEquals(plain, custom);
    assertEquals(plain.hashCode(), custom.hashCode());
    assertEquals(plain.asObject(), custom.asObject());
    assertEquals(plain.asObject().get("arr").asArray(), custom.asObject().get("arr").asArray());
  }

  // Jackson 2

  static com.fasterxml.jackson.databind.ObjectMapper jacksonMapper(int maxDepth) {
    com.fasterxml.jackson.core.JsonFactory factory = com.fasterxml.jackson.core.JsonFactory
        .builder()
        .streamReadConstraints(
            com.fasterxml.jackson.core.StreamReadConstraints.builder().maxNestingDepth(maxDepth)
                .build())
        .streamWriteConstraints(
            com.fasterxml.jackson.core.StreamWriteConstraints.builder().maxNestingDepth(maxDepth)
                .build())
        .build();
    return new com.fasterxml.jackson.databind.ObjectMapper(factory);
  }

  static JacksonJsonCore jacksonCore() {
    return new JacksonJsonCore(jacksonMapper(Integer.MAX_VALUE));
  }

  @Test
  public void testJacksonParsedValueWritesDeepArray() throws IOException {
    String json = deepArray(DEPTH);
    assertEquals(json, jacksonCore().parse(json).toJson());
    assertEquals(json, jacksonCore().parse(json).toString());
    assertEquals(json, jacksonCore().parse(new StringReader(json)).toJson());
  }

  @Test
  public void testJacksonDerivedArrayValuesWriteDeep() {
    JacksonJsonValue value = jacksonCore().parse(deepArray(DEPTH));
    String child = deepArray(DEPTH - 1);

    JacksonJsonArray array = value.asArray();
    assertEquals(deepArray(DEPTH), array.toJson());
    assertEquals(deepArray(DEPTH), array.toString());
    assertEquals(deepArray(DEPTH), array.asValue().toJson());
    assertEquals(child, array.get(0).toJson());
    assertEquals(child, array.iterator().next().toJson());
    assertEquals(child, array.get(0).asArray().toJson());
    assertEquals(child, array.remove(0).toJson());
  }

  @Test
  public void testJacksonDerivedObjectValuesWriteDeep() {
    JacksonJsonValue value = jacksonCore().parse(deepObject(DEPTH));
    String child = deepObject(DEPTH - 1);

    JacksonJsonObject object = value.asObject();
    assertEquals(deepObject(DEPTH), object.toJson());
    assertEquals(deepObject(DEPTH), object.toString());
    assertEquals(deepObject(DEPTH), object.asValue().toJson());
    assertEquals(child, object.get("a").toJson());
    Entry<String, JacksonJsonValue> entry = object.iterator().next();
    assertEquals(child, entry.getValue().toJson());
    assertEquals(child, object.get("a").asObject().toJson());
  }

  @Test
  public void testJacksonOtherWriteSettingsHonored() {
    JacksonJsonCore core = new JacksonJsonCore(new com.fasterxml.jackson.databind.ObjectMapper()
        .enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT));
    String json = core.parse("{\"a\":[1]}").toJson();
    assertTrue(json.contains("\n"), json);
    assertEquals(json, core.parse("{\"a\":[1]}").asObject().toJson());
  }

  @Test
  public void testJacksonDefaultCoreOutputUnchanged() throws IOException {
    com.fasterxml.jackson.databind.JsonNode node =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(SAMPLE);
    JacksonJsonValue value = new JacksonJsonCore().parse(SAMPLE);
    assertEquals(node.toString(), value.toJson());
    assertEquals(node.toString(), value.toString());
    assertEquals(node.toString(), value.asObject().toJson());
    assertEquals(node.get("obj").toString(), value.asObject().get("obj").toJson());
    assertEquals(node.get("arr").toString(), value.asObject().get("arr").asArray().toJson());
  }

  @Test
  public void testJacksonConstructorsWithMapper() throws IOException {
    com.fasterxml.jackson.databind.ObjectMapper mapper = jacksonMapper(Integer.MAX_VALUE);
    com.fasterxml.jackson.databind.JsonNode arrayNode = mapper.readTree(deepArray(DEPTH));
    com.fasterxml.jackson.databind.JsonNode objectNode = mapper.readTree(deepObject(DEPTH));

    assertEquals(deepArray(DEPTH), new JacksonJsonValue(arrayNode, mapper).toJson());
    assertEquals(deepArray(DEPTH),
        new JacksonJsonArray((com.fasterxml.jackson.databind.node.ArrayNode) arrayNode, mapper)
            .toJson());
    assertEquals(deepObject(DEPTH),
        new JacksonJsonObject((com.fasterxml.jackson.databind.node.ObjectNode) objectNode, mapper)
            .toJson());

    // A null mapper falls back to JsonNode#toString()
    com.fasterxml.jackson.databind.JsonNode small = mapper.readTree(SAMPLE);
    assertEquals(small.toString(), new JacksonJsonValue(small, null).toJson());
    assertEquals(small.toString(),
        new JacksonJsonObject((com.fasterxml.jackson.databind.node.ObjectNode) small, null)
            .toJson());
    assertEquals(small.get("arr").toString(),
        new JacksonJsonArray((com.fasterxml.jackson.databind.node.ArrayNode) small.get("arr"),
            null).toJson());

    assertThrows(NullPointerException.class, () -> new JacksonJsonValue(null, mapper));
    assertThrows(NullPointerException.class, () -> new JacksonJsonObject(null, mapper));
    assertThrows(NullPointerException.class, () -> new JacksonJsonArray(null, mapper));
  }

  @Test
  public void testJacksonEqualityIgnoresMapper() {
    JacksonJsonValue custom = jacksonCore().parse(SAMPLE);
    JacksonJsonValue plain = new JacksonJsonCore().parse(SAMPLE);
    assertEquals(plain, custom);
    assertEquals(plain.hashCode(), custom.hashCode());
    assertEquals(plain.asObject(), custom.asObject());
    assertEquals(plain.asObject().get("arr").asArray(), custom.asObject().get("arr").asArray());
  }

  @Test
  public void testJacksonWriteFailureIsWrapped() throws IOException {
    // The mapper's own (lowered) write limit applies too
    com.fasterxml.jackson.databind.ObjectMapper lowLimit = jacksonMapper(2);
    JacksonJsonValue value =
        new JacksonJsonValue(new com.fasterxml.jackson.databind.ObjectMapper().readTree("[[[]]]"),
            lowLimit);
    RuntimeException e = assertThrows(RuntimeException.class, () -> value.toJson());
    assertInstanceOf(com.fasterxml.jackson.core.exc.StreamConstraintsException.class,
        e.getCause());
  }

}
