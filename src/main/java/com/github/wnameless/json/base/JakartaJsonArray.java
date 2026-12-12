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
import java.util.Iterator;
import java.util.stream.IntStream;
import jakarta.json.JsonArray;

/**
 * 
 * The Jakarta implementation of {@link JsonArrayCore}.<br>
 * <br>
 * Jakarta values are immutable, so this wrapper holds a changeable node instead, shared with every
 * wrapper of the same array: a change made through any of them shows in the others and in the
 * parents that hold the array, as it does on the other implementations. See
 * {@link JakartaJsonValue} for what this means for {@link #getSource()}, the reader configuration
 * and threads.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JakartaJsonArray implements JsonArrayCore<JakartaJsonValue> {

  private final JakartaArrayNode node;

  /**
   * Creates a {@link JakartaJsonArray} that wraps given Jakarta JSON-P {@link JsonArray}.
   * 
   * @param jsonArray a Jakarta JSON-P {@link JsonArray}
   * @throws NullPointerException if given jsonArray is null
   */
  public JakartaJsonArray(JsonArray jsonArray) {
    if (jsonArray == null) throw new NullPointerException();
    node = new JakartaArrayNode(jsonArray);
  }

  private JakartaJsonArray(JakartaArrayNode node) {
    this.node = node;
  }

  static JakartaJsonArray of(JakartaArrayNode node) {
    return new JakartaJsonArray(node);
  }

  JakartaArrayNode node() {
    return node;
  }

  @Override
  public void add(JsonSource jsonValue) {
    node.add(JakartaNode.share(jsonValue));
  }

  @Override
  public void set(int index, JsonSource jsonValue) {
    node.set(index, JakartaNode.share(jsonValue));
  }

  @Override
  public JakartaJsonValue remove(int index) {
    return JakartaJsonValue.of(node.remove(index));
  }

  @Override
  public JakartaJsonValue get(int index) {
    return JakartaJsonValue.of(node.get(index));
  }

  @Override
  public int size() {
    return node.size();
  }

  @Override
  public Iterator<JakartaJsonValue> iterator() {
    return new TransformIterator<Integer, JakartaJsonValue>(
        IntStream.range(0, node.size()).iterator(), i -> JakartaJsonValue.of(node.get(i)));
  }

  @Override
  public boolean isObject() {
    return false;
  }

  @Override
  public boolean isArray() {
    return true;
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
    throw new UnsupportedOperationException();
  }

  @Override
  public JakartaJsonArray asArray() {
    return this;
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
    return o instanceof JakartaJsonArray ja && node.build().equals(ja.node.build());
  }

  @Override
  public String toString() {
    return node.build().toString();
  }

}
