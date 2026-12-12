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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map.Entry;
import java.util.Objects;

/**
 * 
 * {@link JsonPrinter} reprints any JSON input into minimal or pretty form. It only uses Java native
 * string processing to generate the output and no additional explicit JSON library is required.
 * It also prints any {@link JsonValueBase} by reading it through its interface alone, so it needs
 * no {@link JsonCore} and works on any implementation, even one with no JSON library behind it.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JsonPrinter {

  private JsonPrinter() {}

  /**
   * Returns a minimal print JSON of any JSON input. Only whitespace changes: strings and numbers are
   * copied as they are. {@link #minimalPrint(JsonValueBase)} prints from a tree instead, and may
   * write them differently.
   * 
   * @param json any JSON
   * @return a minimal print JSON
   */
  public static String minimalPrint(String json) {
    if (json == null) throw new NullPointerException();
    StringBuilder minimalPrintBuilder = new StringBuilder();

    int lookback = -1;
    int backslashCount = 0;
    boolean inQuote = false;
    for (char jsonChar : json.toCharArray()) {
      switch (jsonChar) {
        case '"':
          if (lookback != '\\' || backslashCount % 2 == 0) {
            inQuote = !inQuote;
            minimalPrintBuilder.append(jsonChar);
            break;
          }
        default:
          if (inQuote || !isWhitespace(jsonChar)) {
            minimalPrintBuilder.append(jsonChar);
          }
      }
      if (jsonChar == '\\') {
        backslashCount++;
      } else {
        backslashCount = 0;
      }
      lookback = jsonChar;
    }

    return minimalPrintBuilder.toString();
  }

  /**
   * Prints given {@link JsonValueBase} as minimal JSON, reading it only through the
   * {@link JsonValueBase}, {@link JsonObjectBase} and {@link JsonArrayBase} interfaces. Unlike
   * {@link Jsonable#toJson()} and {@link JsonCore#toJson(JsonValueCore)}, it needs no JSON library,
   * so it works on any implementation, and every implementation is printed by the same rules.
   * Unlike {@link #minimalPrint(String)}, which copies strings and numbers as they are, it writes
   * them by these rules, so {@code minimalPrint(value)} and {@code minimalPrint(value.toJson())}
   * can differ (e.g. {@code 1E+2} and {@code 1e2}):
   * <ul>
   * <li>Object members are printed in the order of {@link JsonObjectBase#iterator()}, null members
   * included.</li>
   * <li>Strings are escaped as {@link #toJsonString(String)} does.</li>
   * <li>Numbers are printed as {@code asBigDecimal().toString()}, which keeps the value and scale
   * exactly, so parsing the output gives the same {@link JsonValueBase#asNumber()} types: e.g.
   * {@code 1e2} is printed as {@code 1E+2} and {@code 1.50} as {@code 1.50}. A negative zero is
   * printed as {@code 0}, since {@link java.math.BigDecimal} has none.</li>
   * <li>A number whose {@link JsonValueBase#asNumber()} is a non-finite {@link Double} or
   * {@link Float}, such as Jackson's default reading of {@code 1e400}, is printed as the string
   * {@code "Infinity"}, {@code "-Infinity"} or {@code "NaN"}, since JSON has no literal for it, as
   * Jackson and json-flattener write it.</li>
   * </ul>
   * Write settings of a JSON library, such as HTML escaping, do not apply: use
   * {@link JsonCore#toJson(JsonValueCore)} for those. The value is read recursively, as
   * {@link JsonValueUtils#toObject(JsonValueBase)} does.
   * 
   * @param jsonValue any {@link JsonValueBase}
   * @return a minimal print JSON
   * @throws NullPointerException if given jsonValue is null
   * @throws IllegalStateException if a value in given jsonValue is not represented as any JSON
   *         value
   */
  public static String minimalPrint(JsonValueBase<?> jsonValue) {
    StringBuilder minimalPrintBuilder = new StringBuilder();
    print(Objects.requireNonNull(jsonValue), minimalPrintBuilder);
    return minimalPrintBuilder.toString();
  }

  private static void print(JsonValueBase<?> jsonValue, StringBuilder builder) {
    if (jsonValue.isNull()) {
      builder.append("null");
    } else if (jsonValue.isBoolean()) {
      builder.append(jsonValue.asBoolean());
    } else if (jsonValue.isString()) {
      appendJsonString(jsonValue.asString(), builder);
    } else if (jsonValue.isNumber()) {
      Number number = jsonValue.asNumber();
      if (number instanceof Double d && !Double.isFinite(d)
          || number instanceof Float f && !Float.isFinite(f)) {
        builder.append('"').append(number).append('"');
      } else {
        builder.append(jsonValue.asBigDecimal());
      }
    } else if (jsonValue.isArray()) {
      builder.append('[');
      String separator = "";
      for (JsonValueBase<?> element : jsonValue.asArray()) {
        builder.append(separator);
        print(element, builder);
        separator = ",";
      }
      builder.append(']');
    } else if (jsonValue.isObject()) {
      builder.append('{');
      String separator = "";
      for (Entry<String, ? extends JsonValueBase<?>> member : jsonValue.asObject()) {
        builder.append(separator);
        appendJsonString(member.getKey(), builder);
        builder.append(':');
        print(member.getValue(), builder);
        separator = ",";
      }
      builder.append('}');
    } else {
      throw new IllegalStateException();
    }
  }

  /**
   * Returns a pretty print JSON of any JSON input.
   * 
   * @param json any JSON
   * @return a pretty print JSON
   */
  public static String prettyPrint(String json) {
    return prettyPrint(json, "  ");
  }

  /**
   * Prints given {@link JsonValueBase} as pretty JSON, by the rules of
   * {@link #minimalPrint(JsonValueBase)} and in the layout of {@link #prettyPrint(String)}.
   * 
   * @param jsonValue any {@link JsonValueBase}
   * @return a pretty print JSON
   * @throws NullPointerException if given jsonValue is null
   * @throws IllegalStateException if a value in given jsonValue is not represented as any JSON
   *         value
   */
  public static String prettyPrint(JsonValueBase<?> jsonValue) {
    return prettyPrint(minimalPrint(jsonValue));
  }

  /**
   * Prints given {@link JsonValueBase} as pretty JSON, by the rules of
   * {@link #minimalPrint(JsonValueBase)} and in the layout of {@link #prettyPrint(String, String)}.
   * 
   * @param jsonValue any {@link JsonValueBase}
   * @param indentStr a string to use as an indent
   * @return a pretty print JSON
   * @throws NullPointerException if given jsonValue is null
   * @throws IllegalStateException if a value in given jsonValue is not represented as any JSON
   *         value
   */
  public static String prettyPrint(JsonValueBase<?> jsonValue, String indentStr) {
    return prettyPrint(minimalPrint(jsonValue), indentStr);
  }

  /**
   * Returns a pretty print JSON of any JSON input.
   * 
   * @param json any JSON
   * @param indentStr a string to use as an indent
   * @return a pretty print JSON
   */
  public static String prettyPrint(String json, String indentStr) {
    if (json == null) throw new NullPointerException();
    StringBuilder prettyPrintBuilder = new StringBuilder();

    int lookback = -1;
    int backslashCount = 0;
    int indentLevel = 0;
    boolean inQuote = false;
    // One entry per open JSON object (false) or array (true), innermost first
    Deque<Boolean> inArrays = new ArrayDeque<>();
    char[] jsonChars = json.toCharArray();
    for (int i = 0; i < jsonChars.length; i++) {
      char jsonChar = jsonChars[i];
      switch (jsonChar) {
        case '"':
          if (lookback != '\\' || backslashCount % 2 == 0) {
            inQuote = !inQuote;
            prettyPrintBuilder.append(jsonChar);
            break;
          }
        case '{':
          prettyPrintBuilder.append(jsonChar);
          if (!inQuote) {
            if (jsonChar == '{') {
              int end = indexOfEmptyEnd(jsonChars, i, '}');
              if (end >= 0) {
                // An empty JSON object is written as "{ }"
                prettyPrintBuilder.append(" }");
                i = end;
                jsonChar = '}';
                break;
              }
            }
            inArrays.push(false);
            indentLevel++;
            appendNewLine(prettyPrintBuilder, indentLevel, indentStr);
          }
          break;
        case '}':
          if (!inQuote) {
            inArrays.poll();
            indentLevel--;
            appendNewLine(prettyPrintBuilder, indentLevel, indentStr);
          }
          prettyPrintBuilder.append(jsonChar);
          break;
        case '[':
          prettyPrintBuilder.append(jsonChar);
          if (!inQuote) {
            int end = indexOfEmptyEnd(jsonChars, i, ']');
            if (end >= 0) {
              // An empty JSON array is written as "[ ]"
              prettyPrintBuilder.append(" ]");
              i = end;
              jsonChar = ']';
              break;
            }
            inArrays.push(true);
            prettyPrintBuilder.append(' ');
          }
          break;
        case ']':
          if (!inQuote) {
            inArrays.poll();
            prettyPrintBuilder.append(' ');
          }
          prettyPrintBuilder.append(jsonChar);
          break;
        case ',':
          prettyPrintBuilder.append(jsonChar);
          if (!inQuote) {
            if (Boolean.TRUE.equals(inArrays.peek())) {
              prettyPrintBuilder.append(' ');
            } else {
              appendNewLine(prettyPrintBuilder, indentLevel, indentStr);
            }
          }
          break;
        case ':':
          if (inQuote) {
            prettyPrintBuilder.append(jsonChar);
          } else {
            prettyPrintBuilder.append(' ');
            prettyPrintBuilder.append(jsonChar);
            prettyPrintBuilder.append(' ');
          }
          break;
        default:
          if (inQuote || !isWhitespace(jsonChar)) {
            prettyPrintBuilder.append(jsonChar);
          }
      }
      if (jsonChar == '\\') {
        backslashCount++;
      } else {
        backslashCount = 0;
      }
      lookback = jsonChar;
    }

    return prettyPrintBuilder.toString();
  }

  /**
   * Returns the index of given end character if only whitespace lies between it and the start
   * index, -1 otherwise.
   */
  private static int indexOfEmptyEnd(char[] jsonChars, int start, char end) {
    for (int i = start + 1; i < jsonChars.length; i++) {
      if (jsonChars[i] == end) return i;
      if (!isWhitespace(jsonChars[i])) return -1;
    }
    return -1;
  }

  // Same characters as the regex \s: JSON whitespace plus vertical tab and form feed
  private static boolean isWhitespace(char jsonChar) {
    return switch (jsonChar) {
      case ' ', '\t', '\n', '\u000B', '\f', '\r' -> true;
      default -> false;
    };
  }

  private static void appendNewLine(StringBuilder stringBuilder, int indentLevel,
      String indentStr) {
    stringBuilder.append('\n');
    for (int i = 0; i < indentLevel; i++) {
      stringBuilder.append(indentStr);
    }
  }

  private static final char[] HEX_DIGITS = "0123456789ABCDEF".toCharArray();

  /**
   * Converts any Java String to the JSON string representation, which is quoted and escaped
   * properly: quotation marks, backslashes and all control characters (U+0000 to U+001F) are
   * escaped. A null is converted to the JSON {@code null}, not to a string.
   * 
   * @param javaString any Java String, or null
   * @return a representation of JSON string, or {@code null} if given javaString is null
   */
  public static String toJsonString(String javaString) {
    if (javaString == null) return "null";

    StringBuilder sb = new StringBuilder();
    appendJsonString(javaString, sb);
    return sb.toString();
  }

  private static void appendJsonString(String javaString, StringBuilder sb) {
    sb.append('"');
    for (int i = 0; i < javaString.length(); i++) {
      char c = javaString.charAt(i);
      switch (c) {
        case '"':
          sb.append('\\');
          sb.append(c);
          break;
        case '\\':
          sb.append("\\\\");
          break;
        case '\b':
          sb.append("\\b");
          break;
        case '\n':
          sb.append("\\n");
          break;
        case '\t':
          sb.append("\\t");
          break;
        case '\f':
          sb.append("\\f");
          break;
        case '\r':
          sb.append("\\r");
          break;
        default:
          if (c < 0x20) {
            // Other control characters must be escaped too (RFC 8259), as Jackson writes them
            sb.append("\\u00").append(HEX_DIGITS[c >> 4]).append(HEX_DIGITS[c & 0xF]);
          } else {
            sb.append(c);
          }
      }
    }
    sb.append('"');
  }

}
