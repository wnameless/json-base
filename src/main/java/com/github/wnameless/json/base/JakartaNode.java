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

import java.util.Objects;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonBuilderFactory;
import jakarta.json.JsonObject;
import jakarta.json.JsonValue;

/**
 * A changeable JSON object or array behind the Jakarta wrappers. Jakarta values are immutable, so
 * the wrappers share these nodes instead: a change made through any wrapper of a node shows in
 * every parent that holds it, as it does on the libraries whose nodes are mutable.
 * <p>
 * A node starts as the Jakarta value it was made from and copies its members or elements only when
 * it is first changed, or when it first hands out a child container. Its children stay Jakarta
 * values until they are handed out, at which point they are replaced, in place, by nodes.
 * {@link #build()} returns the original Jakarta value while nothing in the node has changed.
 * <p>
 * A content slot of a node or of a {@link JakartaJsonValue} holds either a {@link JsonValue} or a
 * {@link JakartaNode}.
 * <p>
 * Since reading creates nodes, nodes lock themselves while they are read or changed: threads that
 * read one tree at once all get the same child nodes, and see complete copies. A node locks its
 * children while it builds, never its parents, so in a tree without cycles the locks are always
 * taken from parent to child.
 */
interface JakartaNode {

  /**
   * Builds the Jakarta values of changed nodes. Json#createObjectBuilder and #createArrayBuilder
   * look up the JSON-P provider on every call, which costs more than building a small object.
   */
  JsonBuilderFactory BUILDERS = Json.createBuilderFactory(null);

  /**
   * Returns the Jakarta value this node holds now. Unchanged nodes, and unchanged parts of changed
   * ones, return the same instances as before.
   *
   * @return a {@link JsonObject} or a {@link JsonArray}
   */
  JsonValue build();

  /**
   * Turns a Jakarta object or array into a node; returns other values as they are.
   *
   * @param value a {@link JsonValue}
   * @return a {@link JakartaNode}, or the given value
   */
  static Object toContent(JsonValue value) {
    return switch (value.getValueType()) {
      case OBJECT -> new JakartaObjectNode((JsonObject) value);
      case ARRAY -> new JakartaArrayNode((JsonArray) value);
      default -> value;
    };
  }

  /**
   * Returns the Jakarta value of a content slot.
   *
   * @param content a {@link JsonValue} or a {@link JakartaNode}
   * @return a {@link JsonValue}
   */
  static JsonValue toJsonValue(Object content) {
    return content instanceof JakartaNode node ? node.build() : (JsonValue) content;
  }

  /**
   * Returns what a parent should hold for a value set into it: the node of a Jakarta wrapper, so
   * that later changes through that wrapper show in the parent, or the source of any other value.
   *
   * @param source a {@link JsonSource}
   * @return a {@link JsonValue} or a {@link JakartaNode}
   * @throws NullPointerException if the value or its source is null
   * @throws ClassCastException if the source is not a Jakarta value
   */
  static Object share(JsonSource source) {
    if (source instanceof JakartaJsonObject object) return object.node();
    if (source instanceof JakartaJsonArray array) return array.node();
    if (source instanceof JakartaJsonValue value) return value.share();
    return (JsonValue) Objects.requireNonNull(source.getSource());
  }

}
