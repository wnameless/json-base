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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Parses the same random JSON text with every core and checks that they all read the same data.
 * <p>
 * Numbers are compared by value, not by Java type: {@link JsonValueBase#asNumber()} may return a
 * different {@link Number} class for the same number on different cores. Jackson parses floats as
 * {@code double} by default, so the cores compared on every number use
 * {@code USE_BIG_DECIMAL_FOR_FLOATS}; the default Jackson cores are compared only on numbers that a
 * {@code double} holds exactly, and by their {@code double} value: they convert a {@code double}
 * with {@code BigDecimal.valueOf}, and before JDK 19 {@code Double.toString} did not always give the
 * shortest decimal (JDK-4511638), e.g. {@code 2.4344550000000002E20} for {@code 2434.455e17} on JDK
 * 17, the baseline CI runs on. org.json does not keep the order of object members, so only the
 * other cores are checked for member order.
 * <p>
 * Gson, org.json and Jakarta keep each number as it is written, so they must also return the same
 * {@link Number} types (see {@link JsonValueUtils#toJavaNumber}). Zero is left out: org.json
 * parses every negative zero as {@code Double -0.0}, which loses how it was written. The Jackson
 * cores are left out: they store numbers in their own forms ({@code double}, or {@link BigDecimal}
 * that Jackson 2 strips of trailing zeros).
 */
public class JsonCoreDifferentialTest {

  private static final int TREES = 5000;

  private static final Map<String, JsonCore<?>> EXACT_CORES = new LinkedHashMap<>();
  static {
    EXACT_CORES.put("Jackson3", new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper
        .builder().enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
        .build()));
    EXACT_CORES.put("Jackson",
        new JacksonJsonCore(new com.fasterxml.jackson.databind.ObjectMapper().enable(
            com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)));
    EXACT_CORES.put("Gson", new GsonJsonCore());
    EXACT_CORES.put("OrgJson", new OrgJsonCore());
    EXACT_CORES.put("Jakarta", new JakartaJsonCore());
  }

  private static final List<String> TYPED_CORES = List.of("Gson", "OrgJson", "Jakarta");

  private static final Map<String, JsonCore<?>> DEFAULT_JACKSON_CORES = new LinkedHashMap<>();
  static {
    DEFAULT_JACKSON_CORES.put("Jackson3 (default)", new Jackson3JsonCore());
    DEFAULT_JACKSON_CORES.put("Jackson (default)", new JacksonJsonCore());
  }

  @Test
  public void testExactCoresReadTheSameData() {
    Random random = new Random(20261211L);
    for (int i = 0; i < TREES; i++) {
      String json = new JsonTextGenerator(random, true).value(0);
      Object expected = JsonValueUtils.toObject(EXACT_CORES.get("Jackson3").parse(json));
      EXACT_CORES.forEach((name, core) -> checkCore(name, core, json, expected, false));

      Object expectedTypes = JsonValueUtils.toObject(EXACT_CORES.get("Gson").parse(json));
      for (String name : TYPED_CORES) {
        Object actual = JsonValueUtils.toObject(EXACT_CORES.get(name).parse(json));
        assertTrue(sameTypes(expectedTypes, actual), () -> name + " number types\n  input:    "
            + json + "\n  expected: " + expectedTypes + "\n  actual:   " + actual);
      }
    }
  }

  @Test
  public void testDefaultJacksonCoresReadTheSameDataOnDoubleSafeNumbers() {
    Random random = new Random(20261212L);
    for (int i = 0; i < TREES; i++) {
      String json = new JsonTextGenerator(random, false).value(0);
      Object expected = JsonValueUtils.toObject(EXACT_CORES.get("Jackson3").parse(json));
      DEFAULT_JACKSON_CORES.forEach((name, core) -> checkCore(name, core, json, expected, true));
    }
  }

  private static void checkCore(String name, JsonCore<?> core, String json, Object expected,
      boolean byDouble) {
    boolean ordered = !name.equals("OrgJson");
    JsonValueCore<?> value = core.parse(json);
    assertSameData(expected, JsonValueUtils.toObject(value), ordered, byDouble, name + " parse",
        json);

    JsonValueCore<?> again = core.parse(json);
    assertEquals(value, again, name + " equals: " + json);
    assertEquals(value.hashCode(), again.hashCode(), name + " hashCode: " + json);

    List<String> outputs = new ArrayList<>();
    outputs.add(value.toJson());
    outputs.add(core.toJson(value));
    outputs.add(JsonPrinter.minimalPrint(value.toJson()));
    outputs.add(JsonPrinter.prettyPrint(value.toJson()));
    // Printed from the tree, with no JSON library
    String printed = JsonPrinter.minimalPrint(value);
    outputs.add(printed);
    outputs.add(JsonPrinter.prettyPrint(value));
    for (String output : outputs) {
      assertSameData(expected, JsonValueUtils.toObject(core.parse(output)), ordered, byDouble,
          name + " reparse of " + output, json);
    }
    // Numbers are printed with their scale, so the reparse returns the same Number types
    Object read = JsonValueUtils.toObject(value);
    Object reread = JsonValueUtils.toObject(core.parse(printed));
    assertTrue(sameTypes(read, reread), () -> name + " number types after printing\n  input:    "
        + json + "\n  printed:  " + printed + "\n  read:     " + read + "\n  reread:   " + reread);
  }

  private static void assertSameData(Object expected, Object actual, boolean ordered,
      boolean byDouble, String what, String json) {
    assertTrue(sameData(expected, actual, ordered, byDouble),
        () -> what + "\n  input:    " + json + "\n  expected: " + expected + "\n  actual:   "
            + actual);
  }

  private static boolean sameData(Object expected, Object actual, boolean ordered,
      boolean byDouble) {
    if (expected instanceof Number e && actual instanceof Number a) {
      if (new BigDecimal(e.toString()).compareTo(new BigDecimal(a.toString())) == 0) return true;
      return byDouble && Double.compare(e.doubleValue(), a.doubleValue()) == 0;
    }
    if (expected instanceof Map<?, ?> e && actual instanceof Map<?, ?> a) {
      if (ordered) {
        if (!new ArrayList<>(e.keySet()).equals(new ArrayList<>(a.keySet()))) return false;
      } else {
        if (!new HashSet<>(e.keySet()).equals(new HashSet<>(a.keySet()))) return false;
      }
      for (Object key : e.keySet()) {
        if (!sameData(e.get(key), a.get(key), ordered, byDouble)) return false;
      }
      return true;
    }
    if (expected instanceof List<?> e && actual instanceof List<?> a) {
      if (e.size() != a.size()) return false;
      for (int i = 0; i < e.size(); i++) {
        if (!sameData(e.get(i), a.get(i), ordered, byDouble)) return false;
      }
      return true;
    }
    return expected == null ? actual == null : expected.equals(actual);
  }

  private static boolean sameTypes(Object expected, Object actual) {
    if (expected instanceof Number e && actual instanceof Number a) {
      return new BigDecimal(e.toString()).signum() == 0 || e.getClass() == a.getClass();
    }
    if (expected instanceof Map<?, ?> e && actual instanceof Map<?, ?> a) {
      for (Object key : e.keySet()) {
        if (!sameTypes(e.get(key), a.get(key))) return false;
      }
      return true;
    }
    if (expected instanceof List<?> e && actual instanceof List<?> a) {
      for (int i = 0; i < e.size(); i++) {
        if (!sameTypes(e.get(i), a.get(i))) return false;
      }
      return true;
    }
    return true;
  }

  /**
   * Writes random JSON text directly, so numbers and strings can take every form JSON allows
   * ({@code 1e2}, {@code 1.50}, {@code -0}, escapes), with random whitespace between tokens.
   */
  private static final class JsonTextGenerator {

    private static final String[] ESCAPES =
        {"\\\"", "\\\\", "\\/", "\\b", "\\f", "\\n", "\\r", "\\t", "\\u00e9", "\\u4e2d",
            "\\ud83d\\ude00", "\\u0000", "\\u001f"};
    private static final String[] RAW = {"a", "Z", "0", " ", "/", "é", "中", "😀", "'", "{", "]"};
    private static final String[] WHITESPACE = {"", "", "", " ", "\n", "\t", "\r\n", "  "};

    private final Random random;
    private final boolean anyNumber;
    private final StringBuilder sb = new StringBuilder();

    JsonTextGenerator(Random random, boolean anyNumber) {
      this.random = random;
      this.anyNumber = anyNumber;
    }

    String value(int depth) {
      sb.setLength(0);
      appendWhitespace();
      appendValue(depth);
      appendWhitespace();
      return sb.toString();
    }

    private void appendValue(int depth) {
      switch (random.nextInt(depth >= 4 ? 4 : 6)) {
        case 0 -> appendNumber();
        case 1 -> appendString("");
        case 2 -> sb.append(random.nextBoolean() ? "true" : random.nextBoolean() ? "false" : "null");
        case 3 -> appendNumber();
        case 4 -> {
          sb.append('[');
          int size = random.nextInt(5);
          appendWhitespace();
          for (int i = 0; i < size; i++) {
            if (i > 0) sb.append(',');
            appendWhitespace();
            appendValue(depth + 1);
            appendWhitespace();
          }
          sb.append(']');
        }
        default -> {
          sb.append('{');
          int size = random.nextInt(5);
          appendWhitespace();
          for (int i = 0; i < size; i++) {
            if (i > 0) sb.append(',');
            appendWhitespace();
            appendString("k" + i + "-"); // the prefix keeps the keys of an object distinct
            appendWhitespace();
            sb.append(':');
            appendWhitespace();
            appendValue(depth + 1);
            appendWhitespace();
          }
          sb.append('}');
        }
      }
    }

    private void appendString(String prefix) {
      sb.append('"').append(prefix);
      int length = random.nextInt(6);
      for (int i = 0; i < length; i++) {
        sb.append(random.nextBoolean() ? ESCAPES[random.nextInt(ESCAPES.length)]
            : RAW[random.nextInt(RAW.length)]);
      }
      sb.append('"');
    }

    private void appendNumber() {
      if (random.nextBoolean()) sb.append('-');
      if (anyNumber) {
        // Any digits and exponent: more digits than a double holds, 1e400, 1e-400, 1.50, -0
        appendDigits(1 + random.nextInt(25));
        if (random.nextBoolean()) sb.append('.').append(digits(1 + random.nextInt(25)));
        if (random.nextInt(3) == 0) {
          sb.append(random.nextBoolean() ? 'e' : 'E').append(new String[] {"", "+", "-"}[random
              .nextInt(3)]).append(random.nextInt(random.nextBoolean() ? 30 : 1000));
        }
      } else if (random.nextBoolean()) {
        // Integers of any size: Jackson keeps them exact
        appendDigits(1 + random.nextInt(25));
      } else {
        // At most 15 significant digits and a small exponent: a double holds them exactly
        int intDigits = 1 + random.nextInt(8);
        appendDigits(intDigits);
        sb.append('.').append(digits(1 + random.nextInt(15 - intDigits)));
        if (random.nextBoolean()) {
          sb.append(random.nextBoolean() ? 'e' : 'E').append(random.nextBoolean() ? "-" : "")
              .append(random.nextInt(20));
        }
      }
    }

    private void appendDigits(int count) {
      if (count == 1 || random.nextInt(4) == 0) {
        sb.append(random.nextInt(10)); // a single digit, which may be 0
      } else {
        sb.append(1 + random.nextInt(9)).append(digits(count - 1)); // no leading zero
      }
    }

    private String digits(int count) {
      StringBuilder digits = new StringBuilder();
      for (int i = 0; i < count; i++) {
        digits.append(random.nextInt(10));
      }
      return digits.toString();
    }

    private void appendWhitespace() {
      sb.append(WHITESPACE[random.nextInt(WHITESPACE.length)]);
    }

  }

}
