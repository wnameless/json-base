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
import java.io.UncheckedIOException;
import java.util.Objects;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 
 * The Jackson implementation of {@link JsonCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public class JacksonJsonCore implements JsonCore<JacksonJsonValue> {

  private ObjectMapper mapper;

  private static class LazyHolder {
    public static final ObjectMapper INSTANCE = new ObjectMapper();
  }

  private ObjectMapper getInstance() {
    return mapper == null ? LazyHolder.INSTANCE : mapper;
  }

  /**
   * Creates a {@link JacksonJsonCore} with a default Jackson 2 {@link ObjectMapper}.
   */
  public JacksonJsonCore() {
    mapper = null;
  }

  /**
   * Creates a {@link JacksonJsonCore} that parses and writes with given Jackson 2
   * {@link ObjectMapper}.
   * 
   * @param mapper a Jackson 2 {@link ObjectMapper}
   * @throws NullPointerException if given mapper is null
   */
  public JacksonJsonCore(ObjectMapper mapper) {
    if (mapper == null) throw new NullPointerException();
    this.mapper = mapper;
  }

  /**
   * Creates a {@link JacksonJsonValue} by given JSON string.
   * 
   * @param json any JSON string
   * @return a {@link JacksonJsonValue}
   * @throws UncheckedIOException if Jackson cannot read given JSON string; its cause is the
   *         {@link JsonProcessingException} Jackson threw
   */
  @Override
  public JacksonJsonValue parse(String json) {
    try {
      return new JacksonJsonValue(getInstance().readTree(json));
    } catch (JsonProcessingException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public JacksonJsonValue parse(Reader jsonReader) throws IOException {
    return new JacksonJsonValue(getInstance().readTree(jsonReader));
  }

  /**
   * Writes given {@link JsonValueCore} as a JSON string with the {@link ObjectMapper} of this
   * {@link JacksonJsonCore}, so its write settings (e.g. {@code StreamWriteConstraints},
   * {@code SerializationFeature.INDENT_OUTPUT}) apply. A {@link JacksonJsonCore} created
   * without an {@link ObjectMapper} returns {@code jsonValue.toJson()}.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a Jackson {@link JsonNode}
   * @return a JSON string
   * @throws IllegalArgumentException if the source of given {@link JsonValueCore} is not a
   *         Jackson {@link JsonNode}
   * @throws UncheckedIOException if the {@link ObjectMapper} cannot write it (e.g. it is nested
   *         deeper than {@code StreamWriteConstraints} allow); its cause is the
   *         {@link JsonProcessingException} Jackson threw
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
          "Source of given JsonValueCore must be a Jackson JsonNode");
    }
    if (mapper == null) return jsonValue.toJson();
    try {
      return mapper.writeValueAsString(node);
    } catch (JsonProcessingException e) {
      throw new UncheckedIOException(e);
    }
  }

  /**
   * Writes given {@link JsonValueBase} as {@link #toJson(JsonValueCore)} does. An
   * {@link UnmodifiableJsonValue}, {@link UnmodifiableJsonObject} or {@link UnmodifiableJsonArray}
   * view is written as the value it wraps. Serializers registered on the {@link ObjectMapper} of this
   * core for {@link JsonNode} see the node a view wraps, as they see any node they write.
   * 
   * @param jsonValue a {@link JsonValueCore} whose source is a Jackson {@link JsonNode}, or an unmodifiable
   *        view of one
   * @return a JSON string
   * @throws IllegalArgumentException if given {@link JsonValueBase}, or the value a view of it
   *         wraps, is not a {@link JsonValueCore} whose source is a Jackson {@link JsonNode}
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
