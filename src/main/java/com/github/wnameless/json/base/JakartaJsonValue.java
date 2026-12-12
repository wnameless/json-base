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
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import jakarta.json.JsonNumber;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;

/**
 * 
 * The Jakarta implementation of {@link JsonValueCore}.<br>
 * <br>
 * Jakarta values are immutable, so to keep the contract of {@link JsonValueCore}, where changes
 * made through nested wrappers show in their parents, the Jakarta wrappers share changeable nodes.
 * An object or array becomes a node when it is first handed out through {@link #asObject()},
 * {@link #asArray()}, {@code get} or iteration; a node copies its members or elements only then, or
 * when it is first changed. This has some consequences that the other implementations do not
 * have:
 * <ul>
 * <li>{@link #getSource()} returns the wrapped Jakarta value until something in it is changed.
 * After a change it returns a Jakarta value built from the changed data: the same instance until
 * the next change, and with the unchanged parts kept as they were.</li>
 * <li>A value built after a change is written with the default configuration. Values parsed by a
 * {@link JakartaJsonCore} keep the configuration of its {@link jakarta.json.JsonReaderFactory}
 * (e.g. {@code JsonGenerator.PRETTY_PRINTING}) only until something in them is changed, and a
 * change deep in a tree rebuilds every object and array above it.</li>
 * <li>Only wrappers handed out by one another share nodes. Two wrappers created separately around
 * the same Jakarta value, e.g. with {@code new JakartaJsonValue(jsonValue)}, do not see each
 * other's changes.</li>
 * <li>Reading can update the nodes, since handing out a container turns it into a node. This is
 * done safely: several threads may read one tree of wrappers at once, as long as none of them
 * changes it.</li>
 * </ul>
 * 
 * @author Wei-Ming Wu
 *
 */
public final class JakartaJsonValue implements JsonValueCore<JakartaJsonValue> {

  private static final AtomicReferenceFieldUpdater<JakartaJsonValue, Object> CONTENT =
      AtomicReferenceFieldUpdater.newUpdater(JakartaJsonValue.class, Object.class, "content");

  // A JsonValue, or a JakartaNode once this value has handed out its object or array. It changes
  // only once, from an object or array to its node, so threads reading at once get the same node.
  private volatile Object content;

  /**
   * Creates a {@link JakartaJsonValue} that wraps given Jakarta JSON-P {@link JsonValue}.
   * 
   * @param jsonValue a Jakarta JSON-P {@link JsonValue}
   * @throws NullPointerException if given jsonValue is null
   */
  public JakartaJsonValue(JsonValue jsonValue) {
    if (jsonValue == null) throw new NullPointerException();
    content = jsonValue;
  }

  private JakartaJsonValue(JakartaNode node) {
    content = node;
  }

  /**
   * Wraps a content slot of a {@link JakartaNode}: a {@link JsonValue} or a {@link JakartaNode}.
   */
  static JakartaJsonValue of(Object content) {
    return content instanceof JakartaNode node ? new JakartaJsonValue(node)
        : new JakartaJsonValue((JsonValue) content);
  }

  /**
   * Returns what a parent should hold for this value: its node, turning an object or array into
   * one first, so later changes through this value show in the parent.
   */
  Object share() {
    if (content instanceof JsonValue value) {
      CONTENT.compareAndSet(this, value, JakartaNode.toContent(value));
    }
    return content;
  }

  private JsonValue.ValueType type() {
    Object content = this.content;
    if (content instanceof JakartaObjectNode) return JsonValue.ValueType.OBJECT;
    if (content instanceof JakartaArrayNode) return JsonValue.ValueType.ARRAY;
    return ((JsonValue) content).getValueType();
  }

  @Override
  public boolean isObject() {
    return type() == JsonValue.ValueType.OBJECT;
  }

  @Override
  public boolean isArray() {
    return type() == JsonValue.ValueType.ARRAY;
  }

  @Override
  public boolean isString() {
    return type() == JsonValue.ValueType.STRING;
  }

  @Override
  public boolean isBoolean() {
    return type() == JsonValue.ValueType.FALSE || type() == JsonValue.ValueType.TRUE;
  }

  @Override
  public boolean isNumber() {
    return type() == JsonValue.ValueType.NUMBER;
  }

  @Override
  public boolean isNull() {
    return type() == JsonValue.ValueType.NULL;
  }

  @Override
  public String asString() {
    return JsonString.class.cast(content).getString();
  }

  @Override
  public boolean asBoolean() {
    if (type() == JsonValue.ValueType.FALSE) return false;
    if (type() == JsonValue.ValueType.TRUE) return true;
    throw new UnsupportedOperationException();
  }

  @Override
  public int asInt() {
    return JsonNumber.class.cast(content).intValue();
  }

  @Override
  public long asLong() {
    return JsonNumber.class.cast(content).longValue();
  }

  @Override
  public BigInteger asBigInteger() {
    return JsonNumber.class.cast(content).bigIntegerValue();
  }

  @Override
  public double asDouble() {
    return JsonNumber.class.cast(content).doubleValue();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return JsonNumber.class.cast(content).bigDecimalValue();
  }

  @Override
  public String toJson() {
    return toString();
  }

  @Override
  public Object getSource() {
    return JakartaNode.toJsonValue(content);
  }

  @Override
  public JakartaJsonObject asObject() {
    return JakartaJsonObject.of((JakartaObjectNode) share());
  }

  @Override
  public JakartaJsonArray asArray() {
    return JakartaJsonArray.of((JakartaArrayNode) share());
  }

  @Override
  public JakartaJsonValue asValue() {
    return this;
  }

  @Override
  public int hashCode() {
    return getSource().hashCode();
  }

  @Override
  public boolean equals(Object o) {
    o = JsonValueUtils.unwrapUnmodifiable(o);
    if (this == o) return true;
    return o instanceof JakartaJsonValue jv && Objects.equals(getSource(), jv.getSource());
  }

  @Override
  public String toString() {
    return getSource().toString();
  }

}
