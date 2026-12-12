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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Iterator;
import java.util.Map.Entry;
import jakarta.json.JsonObject;

/**
 * 
 * The Jakarta implementation of {@link JsonObjectCore}.<br>
 * <br>
 * Jakarta values are immutable, so this wrapper holds a changeable node instead, shared with every
 * wrapper of the same object: a change made through any of them shows in the others and in the
 * parents that hold the object, as it does on the other implementations. See
 * {@link JakartaJsonValue} for what this means for {@link #getSource()}, the reader configuration
 * and threads.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JakartaJsonObject implements JsonObjectCore<JakartaJsonValue> {

  private final JakartaObjectNode node;

  /**
   * Creates a {@link JakartaJsonObject} that wraps given Jakarta JSON-P {@link JsonObject}.
   * 
   * @param jsonObject a Jakarta JSON-P {@link JsonObject}
   * @throws NullPointerException if given jsonObject is null
   */
  public JakartaJsonObject(JsonObject jsonObject) {
    if (jsonObject == null) throw new NullPointerException();
    node = new JakartaObjectNode(jsonObject);
  }

  private JakartaJsonObject(JakartaObjectNode node) {
    this.node = node;
  }

  static JakartaJsonObject of(JakartaObjectNode node) {
    return new JakartaJsonObject(node);
  }

  JakartaObjectNode node() {
    return node;
  }

  @Override
  public void set(String name, JsonSource jsonValue) {
    if (name == null) throw new NullPointerException();
    node.set(name, JakartaNode.share(jsonValue));
  }

  @Override
  public boolean remove(String name) {
    if (name == null) throw new NullPointerException();
    return node.remove(name);
  }

  @Override
  public boolean contains(String name) {
    return node.containsKey(name);
  }

  @Override
  public JakartaJsonValue get(String name) {
    Object content = node.get(name);
    return content == null ? null : JakartaJsonValue.of(content);
  }

  @Override
  public int size() {
    return node.size();
  }

  @Override
  public Iterator<String> names() {
    return node.names().iterator();
  }

  @Override
  public Iterator<Entry<String, JakartaJsonValue>> iterator() {
    return new TransformIterator<String, Entry<String, JakartaJsonValue>>(node.names().iterator(),
        name -> new SimpleImmutableEntry<>(name, JakartaJsonValue.of(node.get(name))));
  }

  @Override
  public boolean isObject() {
    return true;
  }

  @Override
  public boolean isArray() {
    return false;
  }

  @Override
  public boolean isString() {
    return false;
  }

  @Override
  public boolean isBoolean() {
    return false;
  }

  @Override
  public boolean isNumber() {
    return false;
  }

  @Override
  public boolean isNull() {
    return false;
  }

  @Override
  public String asString() {
    throw new UnsupportedOperationException();
  }

  @Override
  public boolean asBoolean() {
    throw new UnsupportedOperationException();
  }

  @Override
  public int asInt() {
    throw new UnsupportedOperationException();
  }

  @Override
  public long asLong() {
    throw new UnsupportedOperationException();
  }

  @Override
  public BigInteger asBigInteger() {
    throw new UnsupportedOperationException();
  }

  @Override
  public double asDouble() {
    throw new UnsupportedOperationException();
  }

  @Override
  public BigDecimal asBigDecimal() {
    throw new UnsupportedOperationException();
  }

  @Override
  public JakartaJsonObject asObject() {
    return this;
  }

  @Override
  public JakartaJsonArray asArray() {
    throw new UnsupportedOperationException();
  }

  @Override
  public JakartaJsonValue asValue() {
    return JakartaJsonValue.of(node);
  }

  @Override
  public Object getSource() {
    return node.build();
  }

  @Override
  public String toJson() {
    return toString();
  }

  @Override
  public int hashCode() {
    return node.build().hashCode();
  }

  @Override
  public boolean equals(Object o) {
    o = JsonValueUtils.unwrapUnmodifiable(o);
    if (this == o) return true;
    return o instanceof JakartaJsonObject jo && node.build().equals(jo.node.build());
  }

  @Override
  public String toString() {
    return node.build().toString();
  }

}
