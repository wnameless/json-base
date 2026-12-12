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
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * {@link JsonPrinter#minimalPrint(JsonValueBase)} and {@link JsonPrinter#prettyPrint(JsonValueBase)}
 * print any {@link JsonValueBase} by the same rules, with no JSON library.
 */
public class JsonPrinterValueTest {

  static List<JsonCore<?>> cores() {
    return List.of(new Jackson3JsonCore(), new JacksonJsonCore(), new GsonJsonCore(),
        new OrgJsonCore(), new JakartaJsonCore());
  }

  /**
   * Returns a {@link JsonValueBase} with no JSON library behind it, made of plain Java values: a
   * {@link Map} is an object, a {@link List} an array, and null is JSON null.
   */
  static JsonValueBase<?> plain(Object o) {
    Class<?> type = o instanceof Map ? JsonObjectBase.class
        : o instanceof List ? JsonArrayBase.class : JsonValueBase.class;
    return (JsonValueBase<?>) Proxy.newProxyInstance(JsonValueBase.class.getClassLoader(),
        new Class<?>[] {type}, (proxy, method, args) -> switch (method.getName()) {
          case "isObject" -> o instanceof Map;
          case "isArray" -> o instanceof List;
          case "isString" -> o instanceof String;
          case "isBoolean" -> o instanceof Boolean;
          case "isNumber" -> o instanceof Number;
          case "isNull" -> o == null;
          case "asString", "asBoolean", "asNumber" -> o;
          case "asBigDecimal" -> new BigDecimal(o.toString());
          case "asObject", "asArray", "asValue" -> proxy;
          case "iterator" -> o instanceof Map<?, ?> map
              ? map.entrySet().stream()
                  .map(e -> new SimpleImmutableEntry<>((String) e.getKey(), plain(e.getValue())))
                  .iterator()
              : ((List<?>) o).stream().map(JsonPrinterValueTest::plain).iterator();
          default -> throw new UnsupportedOperationException(method.getName());
        });
  }

  @Test
  public void testPrintsByTheSameRulesOnEveryCore() {
    String json = "{\"s\":\"q\\\"\\u0001\u00e9\",\"i\":1,\"e\":1e2,\"d\":1.50,\"b\":false,"
        + "\"n\":null,\"a\":[],\"o\":{},\"x\":[{\"y\":[true]}]}";
    String expected = "{\"s\":\"q\\\"\\u0001\u00e9\",\"i\":1,\"e\":1E+2,\"d\":1.50,\"b\":false,"
        + "\"n\":null,\"a\":[],\"o\":{},\"x\":[{\"y\":[true]}]}";
    for (JsonCore<?> core : List.of(new GsonJsonCore(), new JakartaJsonCore(),
        new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
            .enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build()))) {
      assertEquals(expected, JsonPrinter.minimalPrint(core.parse(json)), core.toString());
    }
  }

  @Test
  public void testPrettyPrintHasTheLayoutOfPrettyPrintString() {
    for (JsonCore<?> core : cores()) {
      JsonValueCore<?> value = core.parse(UnmodifiableJsonTest.JSON);
      String minimal = JsonPrinter.minimalPrint(value);
      assertEquals(JsonPrinter.prettyPrint(minimal), JsonPrinter.prettyPrint(value));
      assertEquals(JsonPrinter.prettyPrint(minimal, "\t"), JsonPrinter.prettyPrint(value, "\t"));
      // Views print as the values they wrap
      assertEquals(minimal, JsonPrinter.minimalPrint(JsonValueUtils.unmodifiableValue(value)));
    }
  }

  @Test
  public void testNonFiniteNumbersArePrintedAsStrings() {
    // Jackson reads numbers beyond the double range as non-finite doubles by default
    for (JsonCore<?> core : List.of(new Jackson3JsonCore(), new JacksonJsonCore())) {
      assertEquals("[\"Infinity\",\"-Infinity\",1]",
          JsonPrinter.minimalPrint(core.parse("[1e400,-1e400,1]")));
    }
    assertEquals("[\"NaN\",\"Infinity\",\"-Infinity\",\"NaN\",1.5,2.5]",
        JsonPrinter.minimalPrint(plain(List.of(Double.NaN, Double.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY, Float.NaN, 1.5, 2.5f))));
  }

  @Test
  public void testPrintsValuesWithNoJsonLibrary() {
    Map<String, Object> object = new LinkedHashMap<>();
    object.put("a", Arrays.asList(1, "x\n", null, true, Map.of("b", new BigDecimal("1.50"))));
    object.put("n", null);
    object.put("e", Map.of());
    JsonValueBase<?> value = plain(object);
    assertEquals("{\"a\":[1,\"x\\n\",null,true,{\"b\":1.50}],\"n\":null,\"e\":{}}",
        JsonPrinter.minimalPrint(value));
    assertEquals("{\n  \"a\" : [ 1, \"x\\n\", null, true, {\n    \"b\" : 1.50\n  } ],\n"
        + "  \"n\" : null,\n  \"e\" : { }\n}", JsonPrinter.prettyPrint(value));
    // Cores that keep numbers exactly and members in order read the output back as it was
    for (JsonCore<?> core : List.of(new GsonJsonCore(), new JakartaJsonCore())) {
      assertEquals(JsonPrinter.minimalPrint(value),
          JsonPrinter.minimalPrint(core.parse(JsonPrinter.minimalPrint(value))), core.toString());
    }
  }

  @Test
  public void testValueThatIsNoJsonValueIsRejected() {
    assertThrows(IllegalStateException.class, () -> JsonPrinter.minimalPrint(plain(new Object())));
  }

}
