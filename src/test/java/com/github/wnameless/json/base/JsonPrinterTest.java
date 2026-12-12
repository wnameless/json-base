/*
 *
 * Copyright 2020 Wei-Ming Wu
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
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.io.Resources;

public class JsonPrinterTest {

  @Test
  public void testException() {
    assertThrows(NullPointerException.class, () -> {
      JsonPrinter.minimalPrint((String) null);
    });
    assertThrows(NullPointerException.class, () -> {
      JsonPrinter.prettyPrint((String) null);
    });
    assertThrows(NullPointerException.class, () -> {
      JsonPrinter.minimalPrint((JsonValueBase<?>) null);
    });
    assertThrows(NullPointerException.class, () -> {
      JsonPrinter.prettyPrint((JsonValueBase<?>) null);
    });
    assertThrows(NullPointerException.class, () -> {
      JsonPrinter.prettyPrint((JsonValueBase<?>) null, "  ");
    });
  }

  @Test
  public void testMinimalPrint() throws IOException {
    URL url = Resources.getResource("minimal.json");
    String minimalJson = Resources.toString(url, StandardCharsets.UTF_8);
    url = Resources.getResource("pretty.json");
    String prettyJson = Resources.toString(url, StandardCharsets.UTF_8);

    assertEquals(minimalJson, JsonPrinter.minimalPrint(prettyJson));
  }

  @Test
  public void testWhitespaceSameAsRegex() {
    for (int c = Character.MIN_VALUE; c <= Character.MAX_VALUE; c++) {
      String json = String.valueOf((char) c);
      boolean whitespace = json.matches("\\s");
      assertEquals(whitespace ? "" : json, JsonPrinter.minimalPrint(json));
      assertEquals(json, JsonPrinter.minimalPrint("\"" + json + "\"").substring(1, 2));
    }
  }

  @Test
  public void testPrettyPrint() throws IOException {
    URL url = Resources.getResource("minimal.json");
    String minimalJson = Resources.toString(url, StandardCharsets.UTF_8);
    url = Resources.getResource("pretty.json");
    String prettyJson = Resources.toString(url, StandardCharsets.UTF_8);

    assertEquals(prettyJson, JsonPrinter.prettyPrint(minimalJson));
    assertEquals(prettyJson, JsonPrinter.prettyPrint(prettyJson));
  }

  @Test
  public void testMinimalPrintWithDoubleQuotesEscaped() throws IOException {
    URL url = Resources.getResource("minimal-double-quotes-escaped.json");
    String minimalJson = Resources.toString(url, StandardCharsets.UTF_8);
    url = Resources.getResource("pretty-double-quotes-escaped.json");
    String prettyJson = Resources.toString(url, StandardCharsets.UTF_8);

    assertEquals(minimalJson, JsonPrinter.minimalPrint(prettyJson));
  }

  @Test
  public void testPrettyPrintWithDoubleQuotesEscaped() throws IOException {
    URL url = Resources.getResource("minimal-double-quotes-escaped.json");
    String minimalJson = Resources.toString(url, StandardCharsets.UTF_8);
    url = Resources.getResource("pretty-double-quotes-escaped.json");
    String prettyJson = Resources.toString(url, StandardCharsets.UTF_8);

    assertEquals(prettyJson, JsonPrinter.prettyPrint(minimalJson));
  }

  @Test
  public void testToJsonString() {
    String str = "";
    assertEquals("\"\"", JsonPrinter.toJsonString(str));
    str = null;
    assertEquals("\"\"", JsonPrinter.toJsonString(str));
    str = "\"\\\b\n\t\f\rabc";
    assertEquals("\"\\\"\\\\\\b\\n" + //
        "\\t\\f\\rabc\"", JsonPrinter.toJsonString(str));
  }

  @Test
  public void testToJsonStringEscapesEveryControlCharacter() throws IOException {
    assertEquals("\"\\u0000\\u0001\\u001F\u007f\"",
        JsonPrinter.toJsonString("\u0000\u0001\u001f\u007f"));

    StringBuilder all = new StringBuilder();
    for (char c = 0; c < 0x80; c++) all.append(c);
    all.append("\u00e9\u4e2d\ud83d\ude00");
    String json = JsonPrinter.toJsonString(all.toString());
    for (char c : json.toCharArray()) assertTrue(c >= 0x20, () -> "unescaped U+" + (int) c);
    // Strict parsers read it back as the same string
    assertEquals(all.toString(), MAPPER.readValue(json, String.class));
    assertEquals(all.toString(), new com.google.gson.Gson().fromJson(json, String.class));
  }

  static final ObjectMapper MAPPER = new ObjectMapper();
  // Jackson's default pretty printer, with "\n" instead of the system line separator
  static final ObjectWriter PRETTY_WRITER = MAPPER.writer(
      new DefaultPrettyPrinter().withObjectIndenter(new DefaultIndenter("  ", "\n")));

  static String jacksonPrettyPrint(String json) throws IOException {
    return PRETTY_WRITER.writeValueAsString(MAPPER.readTree(json));
  }

  @Test
  public void testPrettyPrintObjectsInArrays() throws IOException {
    String json = "[{\"a\":1,\"b\":2}]";
    assertEquals("[ {\n  \"a\" : 1,\n  \"b\" : 2\n} ]", JsonPrinter.prettyPrint(json));
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));

    json = "{\"x\":[{\"a\":1,\"b\":2}]}";
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));

    json = "[{\"a\":{\"c\":1},\"b\":2}]";
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));

    json = "[{\"a\":1},{\"b\":2,\"c\":[3,{\"d\":4,\"e\":5}]}]";
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));
  }

  @Test
  public void testPrettyPrintArraysInArrays() throws IOException {
    String json = "[1,[2],3]";
    assertEquals("[ 1, [ 2 ], 3 ]", JsonPrinter.prettyPrint(json));

    json = "{\"a\":[[1],[2,[3]],4],\"b\":5}";
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));
  }

  @Test
  public void testPrettyPrintUnchangedCases() throws IOException {
    assertEquals("{\n  \"a\" : 1,\n  \"b\" : [ 1 ]\n}",
        JsonPrinter.prettyPrint("{\"a\":1,\"b\":[1]}"));
    assertEquals("{\n  \"a\" : 1,\n  \"b\" : {\n    \"c\" : 2\n  }\n}",
        JsonPrinter.prettyPrint("{\"a\":1,\"b\":{\"c\":2}}"));
    assertEquals("[ 1, [ 2 ] ]", JsonPrinter.prettyPrint("[1,[2]]"));
    assertEquals("{\n  \"a\" : [ 1 ],\n  \"b\" : 2\n}",
        JsonPrinter.prettyPrint("{\"a\":[1],\"b\":2}"));
  }

  @Test
  public void testPrettyPrintIgnoresSymbolsInStrings() throws IOException {
    String json = "[{\"a\":\"x, [y]\",\"b\":\"\\\"{,}\\\"\"}]";
    assertEquals("[ {\n  \"a\" : \"x, [y]\",\n  \"b\" : \"\\\"{,}\\\"\"\n} ]",
        JsonPrinter.prettyPrint(json));
    assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));
  }

  @Test
  public void testPrettyPrintEmptyContainers() throws IOException {
    assertEquals("{ }", JsonPrinter.prettyPrint("{}"));
    assertEquals("[ ]", JsonPrinter.prettyPrint("[]"));
    assertEquals("[ { }, [ ] ]", JsonPrinter.prettyPrint("[{},[]]"));
    assertEquals("{\n  \"a\" : { },\n  \"b\" : [ ],\n  \"c\" : [ [ ], { } ]\n}",
        JsonPrinter.prettyPrint("{\"a\":{},\"b\":[],\"c\":[[],{}]}"));
    for (String json : new String[] {"{}", "[]", "[{},[]]", "{\"a\":{},\"b\":[[],{}]}"}) {
      assertEquals(jacksonPrettyPrint(json), JsonPrinter.prettyPrint(json));
    }

    // Whitespace inside, as in pretty printed input
    assertEquals("[ { }, [ ] ]", JsonPrinter.prettyPrint("[ {\n  \n}, [  ] ]"));
    assertEquals("{ }", JsonPrinter.prettyPrint(" { \t\r\n } "));

    // Brackets in strings are not empty containers
    assertEquals("[ \"{}\", \"[]\", \"{ }\" ]",
        JsonPrinter.prettyPrint("[\"{}\",\"[]\",\"{ }\"]"));
    assertEquals("{\n  \"{}\" : \"[ ]\"\n}", JsonPrinter.prettyPrint("{\"{}\":\"[ ]\"}"));
  }

  @Test
  public void testPrettyPrintMalformedInput() {
    // Malformed input is formatted as far as it goes, without exceptions, as before 3.1.1
    assertEquals("[ ", JsonPrinter.prettyPrint("["));
    assertEquals("{\n  ", JsonPrinter.prettyPrint("{ "));
    // An escaped double quote outside a string is treated like "{"
    assertEquals("\\\"\n  ", JsonPrinter.prettyPrint("\\\""));
  }

  static final String[] STRINGS = {"", "a", "x, [y]", "\"{,}\"", "a\\b", "\\\"", "k : v",
      "  sp  ", "\u00e9\u4e2d", "tab\there", "}{][", "line\nbreak"};

  /**
   * Builds a random tree, which may contain empty JSON objects and arrays.
   */
  static JsonNode randomTree(Random random, int depth) {
    JsonNodeFactory factory = JsonNodeFactory.instance;
    switch (random.nextInt(depth <= 0 ? 4 : 7)) {
      case 0:
        return factory.nullNode();
      case 1:
        return factory.booleanNode(random.nextBoolean());
      case 2:
        return factory.textNode(STRINGS[random.nextInt(STRINGS.length)]);
      case 3:
        return random.nextBoolean() ? factory.numberNode(random.nextInt(2000) - 1000)
            : factory.numberNode(random.nextDouble() * 100);
      case 4: {
        ArrayNode array = factory.arrayNode();
        int size = random.nextInt(4);
        for (int i = 0; i < size; i++) {
          array.add(randomTree(random, depth - 1));
        }
        return array;
      }
      default: {
        ObjectNode object = factory.objectNode();
        int size = random.nextInt(4);
        for (int i = 0; i < size; i++) {
          object.set(STRINGS[random.nextInt(STRINGS.length)] + i, randomTree(random, depth - 1));
        }
        return object;
      }
    }
  }

  @Test
  public void testPrettyPrintSameAsJackson() throws IOException {
    Random random = new Random(20261211L);
    for (int i = 0; i < 5000; i++) {
      JsonNode tree = randomTree(random, 5);
      String minimalJson = MAPPER.writeValueAsString(tree);
      String prettyJson = PRETTY_WRITER.writeValueAsString(tree);

      assertEquals(prettyJson, JsonPrinter.prettyPrint(minimalJson), minimalJson);
      assertEquals(prettyJson, JsonPrinter.prettyPrint(prettyJson), minimalJson);
      assertEquals(minimalJson, JsonPrinter.minimalPrint(prettyJson), minimalJson);
    }
  }

}
