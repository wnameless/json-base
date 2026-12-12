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

import java.util.ArrayList;
import java.util.List;
import jakarta.json.JsonArray;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonValue;

/**
 * The {@link JakartaNode} of a JSON array.
 */
final class JakartaArrayNode implements JakartaNode {

  /**
   * The last built Jakarta array, or null after an element of this node was added, set or removed.
   * While {@link #elements} is null it is the array this node was made from.
   */
  private JsonArray built;

  /**
   * The elements as {@link JsonValue}s or {@link JakartaNode}s, or null until first needed.
   */
  private List<Object> elements;

  JakartaArrayNode(JsonArray source) {
    built = source;
  }

  private List<Object> elements() {
    if (elements == null) elements = new ArrayList<>(built);
    return elements;
  }

  synchronized int size() {
    return elements == null ? built.size() : elements.size();
  }

  /**
   * Returns the element at given index, first turning an object or array into a node held by this
   * node, so every wrapper of it shares that node.
   *
   * @throws IndexOutOfBoundsException if the index is out of range
   */
  synchronized Object get(int index) {
    Object content = elements == null ? built.get(index) : elements.get(index);
    if (content instanceof JsonValue value) {
      Object node = JakartaNode.toContent(value);
      if (node != value) elements().set(index, node);
      return node;
    }
    return content;
  }

  synchronized void add(Object content) {
    elements().add(content);
    built = null;
  }

  synchronized void set(int index, Object content) {
    elements().set(index, content);
    built = null;
  }

  synchronized Object remove(int index) {
    Object content = get(index);
    elements().remove(index);
    built = null;
    return content;
  }

  @Override
  public synchronized JsonArray build() {
    if (built != null && (elements == null || childrenUnchanged())) return built;

    JsonArrayBuilder builder = BUILDERS.createArrayBuilder();
    elements.forEach(content -> builder.add(JakartaNode.toJsonValue(content)));
    built = builder.build();
    return built;
  }

  // Whether every child node still builds the instance the last built array holds
  private boolean childrenUnchanged() {
    boolean unchanged = true;
    for (int i = 0; i < elements.size(); i++) {
      if (elements.get(i) instanceof JakartaNode node && node.build() != built.get(i)) {
        unchanged = false;
      }
    }
    return unchanged;
  }

}
