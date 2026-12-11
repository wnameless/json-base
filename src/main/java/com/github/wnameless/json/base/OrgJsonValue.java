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
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONString;
import org.json.JSONTokener;
import org.json.JSONWriter;

/**
 * 
 * The org.json implementation of {@link JsonObjectCore}.
 * 
 * @author Wei-Ming Wu
 *
 */
public final class OrgJsonValue implements JsonValueCore<OrgJsonValue> {

  private final Object jsonValue;

  /**
   * Creates an {@link OrgJsonValue} that wraps given org.json value.
   * 
   * @param jsonValue a {@link Boolean}, {@link String}, {@link Number}, {@link JSONArray},
   *          {@link JSONObject} or {@link JSONObject#NULL}
   * @throws NullPointerException if given jsonValue is null
   * @throws IllegalArgumentException if given jsonValue is not one of the types above
   */
  public OrgJsonValue(Object jsonValue) {
    if (jsonValue == null) throw new NullPointerException();
    if (!(jsonValue instanceof Boolean || jsonValue instanceof String || jsonValue instanceof Number
        || jsonValue instanceof JSONArray || jsonValue instanceof JSONObject
        || jsonValue == JSONObject.NULL)) {
      throw new IllegalArgumentException();
    }
    this.jsonValue = jsonValue;
  }

  /**
   * Creates an {@link OrgJsonValue} from the next value of given {@link JSONTokener}.
   * 
   * @param jsonTokener a {@link JSONTokener}
   * @throws NullPointerException if given jsonTokener is null
   */
  public OrgJsonValue(JSONTokener jsonTokener) {
    if (jsonTokener == null) throw new NullPointerException();
    jsonValue = jsonTokener.nextValue();
  }

  @Override
  public boolean isObject() {
    return jsonValue instanceof JSONObject;
  }

  @Override
  public boolean isArray() {
    return jsonValue instanceof JSONArray;
  }

  @Override
  public boolean isString() {
    return jsonValue instanceof String;
  }

  @Override
  public boolean isBoolean() {
    return jsonValue instanceof Boolean;
  }

  @Override
  public boolean isNumber() {
    return jsonValue instanceof Number;
  }

  @Override
  public boolean isNull() {
    return jsonValue == JSONObject.NULL;
  }

  @Override
  public String asString() {
    return (String) jsonValue;
  }

  @Override
  public boolean asBoolean() {
    return (Boolean) jsonValue;
  }

  @Override
  public int asInt() {
    return ((Number) jsonValue).intValue();
  }

  @Override
  public long asLong() {
    return ((Number) jsonValue).longValue();
  }

  @Override
  public BigInteger asBigInteger() {
    return new BigInteger(jsonValue.toString());
  }

  @Override
  public double asDouble() {
    return ((Number) jsonValue).doubleValue();
  }

  @Override
  public BigDecimal asBigDecimal() {
    return new BigDecimal(jsonValue.toString());
  }

  @Override
  public Number asNumber() {
    return (Number) jsonValue;
  }

  @Override
  public int hashCode() {
    return similarHashCode(jsonValue);
  }

  /**
   * Computes a hash code consistent with {@link JSONObject#similar(Object)} and
   * {@link JSONArray#similar(Object)}, which {@link #equals(Object)} relies on. {@link JSONObject}
   * and {@link JSONArray} do not override {@link Object#hashCode()}, so their own hash codes differ
   * between similar instances.
   * 
   * @param value any org.json value
   * @return a hash code
   */
  static int similarHashCode(Object value) {
    if (value instanceof JSONObject jo) {
      int hash = 0;
      for (String key : jo.keySet()) {
        hash += key.hashCode() ^ similarHashCode(jo.opt(key));
      }
      return hash;
    }
    if (value instanceof JSONArray ja) {
      int hash = 1;
      for (int i = 0; i < ja.length(); i++) {
        hash = 31 * hash + similarHashCode(ja.opt(i));
      }
      return hash;
    }
    if (value instanceof Number n) {
      // Non-finite numbers are never similar unless identical
      if ((n instanceof Double || n instanceof Float) && !Double.isFinite(n.doubleValue())) {
        return n.hashCode();
      }
      // Numbers are similar if their BigDecimal forms (built like org.json does) compare equal
      try {
        return new BigDecimal(n.toString()).stripTrailingZeros().hashCode();
      } catch (NumberFormatException e) {
        return n.getClass().hashCode();
      }
    }
    if (value instanceof JSONString js) {
      return Objects.hashCode(js.toJSONString());
    }
    return Objects.hashCode(value);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof OrgJsonValue jv)) return false;
    if (jsonValue instanceof JSONObject jo) {
      return jo.similar(jv.jsonValue);
    }
    if (jsonValue instanceof JSONArray ja) {
      return ja.similar(jv.jsonValue);
    }
    return Objects.equals(jsonValue, jv.jsonValue);
  }

  @Override
  public String toString() {
    return JSONWriter.valueToString(jsonValue);
  }

  @Override
  public String toJson() {
    return toString();
  }

  @Override
  public Object getSource() {
    return jsonValue;
  }

  @Override
  public OrgJsonObject asObject() {
    return new OrgJsonObject((JSONObject) jsonValue);
  }

  @Override
  public OrgJsonArray asArray() {
    return new OrgJsonArray((JSONArray) jsonValue);
  }

  @Override
  public OrgJsonValue asValue() {
    return this;
  }

}
