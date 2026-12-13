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
import java.util.Objects;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

/**
 * 
 * The GSON implementation of {@link JsonCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public class GsonJsonCore implements JsonCore<GsonJsonValue> {

  // null: the default Gson. Otherwise a copy of the given Gson that serializes nulls
  private final Gson gson;

  private static class LazyHolder {
    public static final Gson INSTANCE = new GsonBuilder().serializeNulls().create();
  }

  private Gson getInstance() {
    return gson == null ? LazyHolder.INSTANCE : gson;
  }

  /**
   * Creates a {@link GsonJsonCore} with a default {@link Gson}, which serializes nulls.
   */
  public GsonJsonCore() {
    gson = null;
  }

  /**
   * Creates a {@link GsonJsonCore} with given {@link Gson}. It parses and writes with a copy of it
   * that always serializes nulls, which only changes writing; given {@link Gson} itself is not
   * changed.
   * 
   * @param gson a {@link Gson}
   * @throws NullPointerException if given gson is null
   */
  public GsonJsonCore(Gson gson) {
    if (gson == null) throw new NullPointerException();
    // serializeNulls only changes writing, so this copy parses exactly as given gson does
    this.gson = gson.newBuilder().serializeNulls().create();
  }

  @Override
  public GsonJsonValue parse(String json) {
    return new GsonJsonValue(getInstance().fromJson(json, JsonElement.class));
  }

  @Override
  public GsonJsonValue parse(Reader jsonReader) throws IOException {
    return new GsonJsonValue(getInstance().fromJson(jsonReader, JsonElement.class));
  }

  /**
   * Writes given {@link JsonValueCore} as a JSON string with the {@link Gson} of this
   * {@link GsonJsonCore}, so its write settings (e.g. {@link GsonBuilder#setPrettyPrinting()},
   * {@link GsonBuilder#disableHtmlEscaping()}) apply. Nulls are always written, even if the
   * {@link Gson} does not {@link GsonBuilder#serializeNulls()}, because dropping them would change
   * the JSON data. To write exactly as a {@link Gson} does, null members dropped included, use
   * {@code gson.toJson(jsonValue.getSource())}. A {@link GsonJsonCore} created without a
   * {@link Gson} returns {@code jsonValue.toJson()}.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a {@link JsonElement}
   * @return a JSON string
   * @throws IllegalArgumentException if the source of given {@link JsonValueCore} is not a
   *         {@link JsonElement}
   */
  @Override
  public String toJson(JsonValueCore<?> jsonValue) {
    return write(jsonValue);
  }

  // Both toJson overloads write here, never through the other overridable one, so a subclass that
  // overrides toJson(JsonValueCore) never receives the value an unmodifiable view wraps
  private String write(JsonValueCore<?> jsonValue) {
    if (!(jsonValue.getSource() instanceof JsonElement element)) {
      throw new IllegalArgumentException(
          "Source of given JsonValueCore must be a Gson JsonElement");
    }
    if (gson == null) return jsonValue.toJson();
    return gson.toJson(element);
  }

  /**
   * Writes given {@link JsonValueBase} as {@link #toJson(JsonValueCore)} does. An
   * {@link UnmodifiableJsonValue}, {@link UnmodifiableJsonObject} or {@link UnmodifiableJsonArray}
   * view is written as the value it wraps.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a Gson {@link JsonElement}, or an unmodifiable
   *        view of one
   * @return a JSON string
   * @throws IllegalArgumentException if given {@link JsonValueBase}, or the value a view of it
   *         wraps, is not a {@link JsonValueCore} whose source is a Gson {@link JsonElement}
   */
  @Override
  public String toJson(JsonValueBase<?> jsonValue) {
    if (!(JsonValueUtils.unwrapUnmodifiable(
        Objects.requireNonNull(jsonValue)) instanceof JsonValueCore<?> value)) {
      throw new IllegalArgumentException("Given JsonValueBase must be a JsonValueCore");
    }
    return write(value);
  }

}
