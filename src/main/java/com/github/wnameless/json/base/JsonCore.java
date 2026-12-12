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

import java.io.IOException;
import java.io.Reader;

/**
 * 
 * {@link JsonCore} provides a wrapper to all kinds of JSON parsers.
 * 
 * @author Wei-Ming Wu
 *
 * @param <JVC> the type of a JSON implementation wrapper
 */
public interface JsonCore<JVC extends JsonValueCore<JVC>> {

  /**
   * Creates a {@link JsonValueCore} by given JSON string.<br>
   * <br>
   * What happens to input that is not a JSON text, such as an empty string, content after the value
   * or lenient syntax, is up to the JSON library: it may throw or accept it. For an empty input,
   * Jackson returns a MissingNode, whose {@code isXxx()} methods all return false, so
   * {@link JsonValueUtils#toObject(JsonValueBase)}, {@code toMap()} and {@link JsonPrinter} throw
   * {@link IllegalStateException} when they read it.
   * 
   * @param json any JSON string
   * @return a {@link JsonValueCore}
   */
  JsonValueCore<JVC> parse(String json);

  /**
   * Creates a {@link JsonValueCore} by given JSON string reader. Input that is not a JSON text is
   * handled by the JSON library, as in {@link #parse(String)}.
   * 
   * @param jsonReader any JSON string reader
   * @return a {@link JsonValueCore}
   * @throws IOException if error occurs during reading
   */
  JsonValueCore<JVC> parse(Reader jsonReader) throws IOException;

  /**
   * Writes given {@link JsonValueCore} as a JSON string with the settings of this {@link JsonCore},
   * which {@link Jsonable#toJson()} of the value itself does not know about.<br>
   * <br>
   * The default implementation returns {@code jsonValue.toJson()}.
   * 
   * @param jsonValue a {@link JsonValueCore} of the JSON implementation of this {@link JsonCore}
   * @return a JSON string
   * @throws IllegalArgumentException if this {@link JsonCore} cannot write given
   *         {@link JsonValueCore}
   */
  default String toJson(JsonValueCore<?> jsonValue) {
    return jsonValue.toJson();
  }

  /**
   * Writes given {@link JsonValueBase}, such as an {@link UnmodifiableJsonValue} view, as a JSON
   * string with the settings of this {@link JsonCore}, as {@link #toJson(JsonValueCore)} does.<br>
   * <br>
   * The default implementation passes a {@link JsonValueCore} to {@link #toJson(JsonValueCore)} and
   * returns {@code jsonValue.toJson()} for anything else. It does not unwrap views, so
   * implementations outside this library never get hold of the value a view wraps. The cores of
   * this library that write with their own settings unwrap views themselves.
   * 
   * @param jsonValue a {@link JsonValueBase} of the JSON implementation of this {@link JsonCore}, or
   *        an unmodifiable view of one
   * @return a JSON string
   * @throws IllegalArgumentException if this {@link JsonCore} cannot write given
   *         {@link JsonValueBase}
   */
  default String toJson(JsonValueBase<?> jsonValue) {
    if (jsonValue instanceof JsonValueCore<?> value) return toJson(value);
    return jsonValue.toJson();
  }

}
