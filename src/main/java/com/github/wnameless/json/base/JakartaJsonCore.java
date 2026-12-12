/*
 *
 * Copyright 2022 Wei-Ming Wu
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
import java.io.StringReader;
import jakarta.json.Json;
import jakarta.json.JsonReaderFactory;

/**
 * 
 * The Jakarta implementation of {@link JsonCore}.<br>
 * <br>
 * It uses the default {@link JsonCore#toJson(JsonValueCore)}, which returns
 * {@code jsonValue.toJson()}: a {@link JsonReaderFactory} does not expose the writer settings in
 * its configuration (e.g. {@code JsonGenerator.PRETTY_PRINTING}). Parsson keeps that configuration
 * in the values it parses, so they and the values derived from them are written with it. But once
 * something in a value is changed by {@code set}, {@code add} or {@code remove}, that object or
 * array and every one above it are rebuilt with the default configuration, and are written
 * without it, as is any value not parsed by this {@link JakartaJsonCore}. See
 * {@link JakartaJsonValue}.
 * 
 * @author Wei-Ming Wu
 *
 */
public class JakartaJsonCore implements JsonCore<JakartaJsonValue> {

  // Json#createReader looks up the JSON-P provider on every call, which costs more than parsing
  // a small value, so the default factory is created once
  private static class LazyHolder {
    public static final JsonReaderFactory INSTANCE = Json.createReaderFactory(null);
  }

  private final JsonReaderFactory factory;

  /**
   * Creates a {@link JakartaJsonCore} that reads as {@link Json#createReader} does: with the default
   * JSON-P provider and no configuration. It shares one {@link JsonReaderFactory} for that.
   */
  public JakartaJsonCore() {
    factory = LazyHolder.INSTANCE;
  }

  /**
   * Creates a {@link JakartaJsonCore} that reads with given {@link JsonReaderFactory}.
   * 
   * @param factory a {@link JsonReaderFactory}
   * @throws NullPointerException if given factory is null
   */
  public JakartaJsonCore(JsonReaderFactory factory) {
    if (factory == null) throw new NullPointerException();
    this.factory = factory;
  }

  @Override
  public JakartaJsonValue parse(String json) {
    return new JakartaJsonValue(factory.createReader(new StringReader(json)).readValue());
  }

  @Override
  public JakartaJsonValue parse(Reader jsonReader) throws IOException {
    return new JakartaJsonValue(factory.createReader(jsonReader).readValue());
  }

}
