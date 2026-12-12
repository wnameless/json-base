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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonValue;

/**
 * The {@link JakartaNode} of a JSON object.
 */
final class JakartaObjectNode implements JakartaNode {

  /**
   * The last built Jakarta object, or null after a member of this node was set or removed. While
   * {@link #members} is null it is the object this node was made from.
   */
  private JsonObject built;

  /**
   * The members as {@link JsonValue}s or {@link JakartaNode}s, or null until first needed.
   */
  private Map<String, Object> members;

  JakartaObjectNode(JsonObject source) {
    built = source;
  }

  private Map<String, Object> members() {
    if (members == null) members = new LinkedHashMap<>(built);
    return members;
  }

  synchronized int size() {
    return members == null ? built.size() : members.size();
  }

  synchronized boolean containsKey(String name) {
    return members == null ? built.containsKey(name) : members.containsKey(name);
  }

  /**
   * Returns the names; the set cannot be changed through. It may be iterated while other threads
   * read this node, since reading only replaces the values of existing members.
   */
  synchronized Set<String> names() {
    return Collections.unmodifiableSet(members == null ? built.keySet() : members.keySet());
  }

  /**
   * Returns the member of given name, first turning an object or array into a node held by this
   * node, so every wrapper of it shares that node; null if there is no such member.
   */
  synchronized Object get(String name) {
    Object content = members == null ? built.get(name) : members.get(name);
    if (content instanceof JsonValue value) {
      Object node = JakartaNode.toContent(value);
      if (node != value) members().put(name, node);
      return node;
    }
    return content;
  }

  synchronized void set(String name, Object content) {
    members().put(name, content);
    built = null;
  }

  synchronized boolean remove(String name) {
    if (!containsKey(name)) return false;
    members().remove(name);
    built = null;
    return true;
  }

  @Override
  public synchronized JsonObject build() {
    if (built != null && (members == null || childrenUnchanged())) return built;

    JsonObjectBuilder builder = BUILDERS.createObjectBuilder();
    members.forEach((name, content) -> builder.add(name, JakartaNode.toJsonValue(content)));
    built = builder.build();
    return built;
  }

  // Whether every child node still builds the instance the last built object holds
  private boolean childrenUnchanged() {
    boolean unchanged = true;
    for (Map.Entry<String, Object> member : members.entrySet()) {
      if (member.getValue() instanceof JakartaNode node
          && node.build() != built.get(member.getKey())) {
        unchanged = false;
      }
    }
    return unchanged;
  }

}
