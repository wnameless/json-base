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

import java.io.IOException;
import java.io.Reader;
import java.util.Objects;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * 
 * The Jackson 3 implementation of {@link JsonCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public class Jackson3JsonCore implements JsonCore<Jackson3JsonValue> {

  private ObjectMapper mapper;

  private static class LazyHolder {
    public static final ObjectMapper INSTANCE = new ObjectMapper();
  }

  private ObjectMapper getInstance() {
    return mapper == null ? LazyHolder.INSTANCE : mapper;
  }

  /**
   * Creates a {@link Jackson3JsonCore} with a default Jackson 3 {@link ObjectMapper}.
   */
  public Jackson3JsonCore() {
    mapper = null;
  }

  /**
   * Creates a {@link Jackson3JsonCore} that parses and writes with given Jackson 3
   * {@link ObjectMapper}.
   * 
   * @param mapper a Jackson 3 {@link ObjectMapper}
   * @throws NullPointerException if given mapper is null
   */
  public Jackson3JsonCore(ObjectMapper mapper) {
    if (mapper == null) throw new NullPointerException();
    this.mapper = mapper;
  }

  @Override
  public Jackson3JsonValue parse(String json) {
    return new Jackson3JsonValue(getInstance().readTree(json));
  }

  @Override
  public Jackson3JsonValue parse(Reader jsonReader) throws IOException {
    return new Jackson3JsonValue(getInstance().readTree(jsonReader));
  }

  /**
   * Writes given {@link JsonValueCore} as a JSON string with the {@link ObjectMapper} of this
   * {@link Jackson3JsonCore}, so its write settings (e.g. {@code StreamWriteConstraints},
   * {@code SerializationFeature.INDENT_OUTPUT}) apply. A {@link Jackson3JsonCore} created
   * without an {@link ObjectMapper} returns {@code jsonValue.toJson()}.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a Jackson 3 {@link JsonNode}
   * @return a JSON string
   * @throws IllegalArgumentException if the source of given {@link JsonValueCore} is not a
   *         Jackson 3 {@link JsonNode}
   */
  @Override
  public String toJson(JsonValueCore<?> jsonValue) {
    return write(jsonValue);
  }

  // Both toJson overloads write here, never through the other overridable one, so a subclass that
  // overrides toJson(JsonValueCore) never receives the value an unmodifiable view wraps
  private String write(JsonValueCore<?> jsonValue) {
    if (!(jsonValue.getSource() instanceof JsonNode node)) {
      throw new IllegalArgumentException(
          "Source of given JsonValueCore must be a Jackson 3 JsonNode");
    }
    if (mapper == null) return jsonValue.toJson();
    return mapper.writeValueAsString(node);
  }

  /**
   * Writes given {@link JsonValueBase} as {@link #toJson(JsonValueCore)} does. An
   * {@link UnmodifiableJsonValue}, {@link UnmodifiableJsonObject} or {@link UnmodifiableJsonArray}
   * view is written as the value it wraps. Serializers registered on the {@link ObjectMapper} of this
   * core for {@link JsonNode} see the node a view wraps, as they see any node they write.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a Jackson 3 {@link JsonNode}, or an unmodifiable
   *        view of one
   * @return a JSON string
   * @throws IllegalArgumentException if given {@link JsonValueBase}, or the value a view of it
   *         wraps, is not a {@link JsonValueCore} whose source is a Jackson 3 {@link JsonNode}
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
