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
import jakarta.json.Json;

/**
 * {@link JsonCore#toJson(JsonValueCore)} writes with the settings of the core: the Jackson cores
 * use their own {@code ObjectMapper}, not the static default one behind
 * {@code JsonNode#toString()}. The values themselves carry no settings.
 */
public class JsonCoreToJsonTest {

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
  public void testJackson3WritesDeepValues() throws IOException {
    Jackson3JsonCore core = jackson3Core();
    String array = deepArray(DEPTH);
    String object = deepObject(DEPTH);

    assertEquals(array, core.toJson(core.parse(array)));
    assertEquals(array, core.toJson(core.parse(new StringReader(array))));
    assertEquals(object, core.toJson(core.parse(object)));
  }

  @Test
  public void testJackson3WritesDerivedValues() {
    Jackson3JsonCore core = jackson3Core();
    String child = deepArray(DEPTH - 1);
    Jackson3JsonArray array = core.parse(deepArray(DEPTH)).asArray();
    assertEquals(deepArray(DEPTH), core.toJson(array));
    assertEquals(child, core.toJson(array.get(0)));
    assertEquals(child, core.toJson(array.iterator().next()));

    Jackson3JsonObject object = core.parse(deepObject(DEPTH)).asObject();
    Entry<String, Jackson3JsonValue> entry = object.iterator().next();
    assertEquals(deepObject(DEPTH), core.toJson(object));
    assertEquals(deepObject(DEPTH - 1), core.toJson(object.get("a")));
    assertEquals(deepObject(DEPTH - 1), core.toJson(entry.getValue()));
  }

  @Test
  public void testJackson3WritesValuesNotCreatedByItself() {
    tools.jackson.databind.JsonNode node =
        jackson3Mapper(Integer.MAX_VALUE).readTree(deepArray(DEPTH));
    assertEquals(deepArray(DEPTH), jackson3Core().toJson(new Jackson3JsonValue(node)));
    assertEquals(deepArray(DEPTH), jackson3Core().toJson(
        new Jackson3JsonArray((tools.jackson.databind.node.ArrayNode) node)));
  }

  @Test
  public void testJackson3OtherWriteSettingsHonored() {
    Jackson3JsonCore core = new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
        .enable(tools.jackson.databind.SerializationFeature.INDENT_OUTPUT).build());
    Jackson3JsonValue value = core.parse("{\"a\":[1]}");
    assertTrue(core.toJson(value).contains("\n"));
    // The value itself carries no settings
    assertEquals("{\"a\":[1]}", value.toJson());
  }

  @Test
  public void testJackson3DefaultCoreWritesLikeValue() {
    Jackson3JsonCore core = new Jackson3JsonCore();
    Jackson3JsonValue value = core.parse(SAMPLE);
    assertEquals(value.toJson(), core.toJson(value));
    assertEquals(value.asObject().get("arr").toJson(), core.toJson(value.asObject().get("arr")));
  }

  @Test
  public void testJackson3RejectsForeignValues() {
    assertThrows(IllegalArgumentException.class,
        () -> jackson3Core().toJson(new GsonJsonCore().parse("[]")));
    assertThrows(IllegalArgumentException.class,
        () -> new Jackson3JsonCore().toJson(new JacksonJsonCore().parse("[]")));
  }

  // Jackson 2

  static com.fasterxml.jackson.databind.ObjectMapper jacksonMapper(int maxDepth) {
    com.fasterxml.jackson.core.JsonFactory factory = com.fasterxml.jackson.core.JsonFactory
        .builder()
        .streamReadConstraints(com.fasterxml.jackson.core.StreamReadConstraints.builder()
            .maxNestingDepth(maxDepth).build())
        .streamWriteConstraints(com.fasterxml.jackson.core.StreamWriteConstraints.builder()
            .maxNestingDepth(maxDepth).build())
        .build();
    return new com.fasterxml.jackson.databind.ObjectMapper(factory);
  }

  static JacksonJsonCore jacksonCore() {
    return new JacksonJsonCore(jacksonMapper(Integer.MAX_VALUE));
  }

  @Test
  public void testJacksonWritesDeepValues() throws IOException {
    JacksonJsonCore core = jacksonCore();
    String array = deepArray(DEPTH);
    String object = deepObject(DEPTH);

    assertEquals(array, core.toJson(core.parse(array)));
    assertEquals(array, core.toJson(core.parse(new StringReader(array))));
    assertEquals(object, core.toJson(core.parse(object)));
  }

  @Test
  public void testJacksonWritesDerivedValues() {
    JacksonJsonCore core = jacksonCore();
    String child = deepArray(DEPTH - 1);
    JacksonJsonArray array = core.parse(deepArray(DEPTH)).asArray();
    assertEquals(deepArray(DEPTH), core.toJson(array));
    assertEquals(child, core.toJson(array.get(0)));
    assertEquals(child, core.toJson(array.iterator().next()));

    JacksonJsonObject object = core.parse(deepObject(DEPTH)).asObject();
    Entry<String, JacksonJsonValue> entry = object.iterator().next();
    assertEquals(deepObject(DEPTH), core.toJson(object));
    assertEquals(deepObject(DEPTH - 1), core.toJson(object.get("a")));
    assertEquals(deepObject(DEPTH - 1), core.toJson(entry.getValue()));
  }

  @Test
  public void testJacksonOtherWriteSettingsHonored() {
    JacksonJsonCore core = new JacksonJsonCore(new com.fasterxml.jackson.databind.ObjectMapper()
        .enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT));
    JacksonJsonValue value = core.parse("{\"a\":[1]}");
    assertTrue(core.toJson(value).contains("\n"));
    // The value itself carries no settings
    assertEquals("{\"a\":[1]}", value.toJson());
  }

  @Test
  public void testJacksonDefaultCoreWritesLikeValue() {
    JacksonJsonCore core = new JacksonJsonCore();
    JacksonJsonValue value = core.parse(SAMPLE);
    assertEquals(value.toJson(), core.toJson(value));
    assertEquals(value.asObject().get("arr").toJson(), core.toJson(value.asObject().get("arr")));
  }

  @Test
  public void testJacksonRejectsForeignValues() {
    assertThrows(IllegalArgumentException.class,
        () -> jacksonCore().toJson(new GsonJsonCore().parse("[]")));
    assertThrows(IllegalArgumentException.class,
        () -> new JacksonJsonCore().toJson(new Jackson3JsonCore().parse("[]")));
  }

  @Test
  public void testJacksonWriteFailureIsWrapped() throws IOException {
    // The core's own (lowered) write limit applies too
    JacksonJsonCore core = new JacksonJsonCore(jacksonMapper(2));
    JacksonJsonValue value = new JacksonJsonCore().parse("[[[]]]");
    java.io.UncheckedIOException e =
        assertThrows(java.io.UncheckedIOException.class, () -> core.toJson(value));
    assertInstanceOf(com.fasterxml.jackson.core.exc.StreamConstraintsException.class,
        e.getCause());
    // Still a RuntimeException, so code that caught one before still does
    assertInstanceOf(RuntimeException.class, e);
  }

  // Gson

  @Test
  public void testGsonWritesWithItsSettings() {
    GsonJsonCore pretty = new GsonJsonCore(
        new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create());
    GsonJsonValue value = pretty.parse("{\"a\":[\"<b>\"]}");
    assertEquals("{\n  \"a\": [\n    \"<b>\"\n  ]\n}", pretty.toJson(value));
    assertEquals("{\n  \"a\": [\n    \"<b>\"\n  ]\n}", pretty.toJson(value.asObject()));
    assertEquals("[\n  \"<b>\"\n]", pretty.toJson(value.asObject().get("a").asArray()));
    // The value itself carries no settings
    assertEquals("{\"a\":[\"<b>\"]}", value.toJson());

    // HTML escaping is on by default in Gson
    GsonJsonCore escaping = new GsonJsonCore(new com.google.gson.Gson());
    assertEquals("[\"\\u003cb\\u003e\"]", escaping.toJson(escaping.parse("[\"<b>\"]")));
  }

  @Test
  public void testGsonAlwaysWritesNulls() {
    // new Gson() does not serializeNulls, but the JSON data must not change
    GsonJsonCore core = new GsonJsonCore(new com.google.gson.Gson());
    String json = "{\"a\":null,\"b\":[null,{\"c\":null}]}";
    assertEquals(json, core.toJson(core.parse(json)));
  }

  @Test
  public void testGsonDefaultCoreWritesLikeValue() {
    GsonJsonCore core = new GsonJsonCore();
    GsonJsonValue value = core.parse(SAMPLE);
    assertEquals(value.toJson(), core.toJson(value));
  }

  @Test
  public void testGsonRejectsForeignValues() {
    assertThrows(IllegalArgumentException.class,
        () -> new GsonJsonCore(new com.google.gson.Gson()).toJson(new OrgJsonCore().parse("[]")));
    assertThrows(IllegalArgumentException.class,
        () -> new GsonJsonCore().toJson(new Jackson3JsonCore().parse("[]")));
  }

  // Other cores use the default implementation

  @Test
  public void testDefaultImplementation() {
    OrgJsonCore org = new OrgJsonCore();
    assertEquals(org.parse(SAMPLE).toJson(), org.toJson(org.parse(SAMPLE)));
    JakartaJsonCore jakarta = new JakartaJsonCore(Json.createReaderFactory(null));
    assertEquals(jakarta.parse(SAMPLE).toJson(), jakarta.toJson(jakarta.parse(SAMPLE)));
  }

  // JsonCore#toJson(JsonValueBase): views and values typed as JsonValueBase are written with the
  // settings of the core, as the values they wrap are

  static void assertWritesViewsLikeValues(JsonCore<?> core) {
    JsonValueCore<?> value = core.parse(SAMPLE);
    JsonObjectCore<?> object = value.asObject();
    JsonArrayCore<?> array = object.get("arr").asArray();
    JsonValueBase<?> base = value;
    assertEquals(core.toJson(value), core.toJson(base));
    assertEquals(core.toJson(value), core.toJson(JsonValueUtils.unmodifiableValue(value)));
    assertEquals(core.toJson(object), core.toJson(JsonValueUtils.unmodifiableObject(object)));
    assertEquals(core.toJson(array), core.toJson(JsonValueUtils.unmodifiableArray(array)));
  }

  @Test
  public void testCoresWriteViewsLikeValues() {
    assertWritesViewsLikeValues(new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper
        .builder().enable(tools.jackson.databind.SerializationFeature.INDENT_OUTPUT).build()));
    assertWritesViewsLikeValues(new JacksonJsonCore(new com.fasterxml.jackson.databind.ObjectMapper()
        .enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT)));
    assertWritesViewsLikeValues(
        new GsonJsonCore(new com.google.gson.GsonBuilder().setPrettyPrinting().create()));
    assertWritesViewsLikeValues(new Jackson3JsonCore());
    assertWritesViewsLikeValues(new JacksonJsonCore());
    assertWritesViewsLikeValues(new GsonJsonCore());
    assertWritesViewsLikeValues(new OrgJsonCore());
    assertWritesViewsLikeValues(new JakartaJsonCore());

    JsonValueCore<?> value = new Jackson3JsonCore().parse(SAMPLE);
    assertTrue(new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
        .enable(tools.jackson.databind.SerializationFeature.INDENT_OUTPUT).build())
        .toJson(JsonValueUtils.unmodifiableValue(value)).contains("\n"));
  }

  @Test
  public void testCoresRejectViewsOfOtherLibrariesAndForeignValues() {
    JsonValueBase<?> gsonView = JsonValueUtils.unmodifiableValue(new GsonJsonCore().parse("[]"));
    JsonValueBase<?> jackson3View =
        JsonValueUtils.unmodifiableValue(new Jackson3JsonCore().parse("[]"));
    // A JsonValueBase from outside this library, which is no JsonValueCore
    JsonValueBase<?> foreign = UnmodifiableJsonTest.foreign(JsonValueBase.class,
        new GsonJsonCore().parse("[]"), java.util.Map.of());

    for (JsonCore<?> core : java.util.List.<JsonCore<?>>of(new Jackson3JsonCore(),
        new JacksonJsonCore(), new GsonJsonCore())) {
      JsonValueBase<?> otherView = core instanceof GsonJsonCore ? jackson3View : gsonView;
      assertThrows(IllegalArgumentException.class, () -> core.toJson(otherView));
      assertThrows(IllegalArgumentException.class, () -> core.toJson(foreign));
      assertThrows(IllegalArgumentException.class,
          () -> core.toJson(JsonValueUtils.unmodifiableValue(foreign)));
      assertThrows(NullPointerException.class, () -> core.toJson((JsonValueBase<?>) null));
    }
    // The default implementation writes any value with its own toJson, and never unwraps a view
    assertEquals("[]", new OrgJsonCore().toJson(foreign));
    assertEquals("[]", new JakartaJsonCore().toJson(gsonView));
  }

  @Test
  public void testSubclassesNeverReceiveTheValueAViewWraps() {
    java.util.List<JsonValueCore<?>> received = new java.util.ArrayList<>();
    java.util.List<JsonCore<?>> subclasses = java.util.List.of(new Jackson3JsonCore() {
      @Override
      public String toJson(JsonValueCore<?> jsonValue) {
        received.add(jsonValue);
        return super.toJson(jsonValue);
      }
    }, new JacksonJsonCore() {
      @Override
      public String toJson(JsonValueCore<?> jsonValue) {
        received.add(jsonValue);
        return super.toJson(jsonValue);
      }
    }, new GsonJsonCore() {
      @Override
      public String toJson(JsonValueCore<?> jsonValue) {
        received.add(jsonValue);
        return super.toJson(jsonValue);
      }
    });
    for (JsonCore<?> core : subclasses) {
      JsonValueCore<?> value = core.parse(SAMPLE);
      assertEquals(value.toJson(), core.toJson(JsonValueUtils.unmodifiableValue(value)));
      assertEquals(value.toJson(), core.toJson(JsonValueUtils.unmodifiableObject(value.asObject())));
    }
    assertEquals(java.util.List.of(), received);
  }

  @Test
  public void testDefaultWritesCoreValuesWithTheCoreAndViewsWithTheirOwnToJson() {
    java.util.List<JsonValueCore<?>> received = new java.util.ArrayList<>();
    // A JsonCore from outside this library, which writes with its own settings
    JsonCore<GsonJsonValue> outside = new JsonCore<GsonJsonValue>() {
      @Override
      public GsonJsonValue parse(String json) {
        return new GsonJsonCore().parse(json);
      }

      @Override
      public GsonJsonValue parse(java.io.Reader jsonReader) throws IOException {
        return new GsonJsonCore().parse(jsonReader);
      }

      @Override
      public String toJson(JsonValueCore<?> jsonValue) {
        received.add(jsonValue);
        return "written by the core";
      }
    };
    JsonValueCore<?> value = outside.parse("[1]");
    JsonValueBase<?> base = value;
    assertEquals("written by the core", outside.toJson(base));
    assertEquals(java.util.List.of(value), received);

    received.clear();
    assertEquals("[1]", outside.toJson(JsonValueUtils.unmodifiableValue(value)));
    assertEquals(java.util.List.of(), received);
  }

}
