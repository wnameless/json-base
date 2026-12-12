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

import static com.github.wnameless.json.base.JsonValueUtils.unmodifiableArray;
import static com.github.wnameless.json.base.JsonValueUtils.unmodifiableObject;
import static com.github.wnameless.json.base.JsonValueUtils.unmodifiableValue;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONString;
import org.junit.jupiter.api.Test;
import com.google.common.testing.EqualsTester;

/**
 * Wrappers of the same JSON implementation are equal only if their JSON data are equal.
 */
public class JsonEqualityTest {

  static final String JSON_1 = "{\"a\":[1,\"x\"]}";
  static final String JSON_2 = "{\"a\":[2,\"y\"]}";

  static void testEquality(JsonCore<?> core) {
    JsonValueCore<?> v1 = core.parse(JSON_1);
    JsonValueCore<?> v1Copy = core.parse(JSON_1);
    JsonValueCore<?> v2 = core.parse(JSON_2);

    new EqualsTester().addEqualityGroup(v1, v1Copy).addEqualityGroup(v2).testEquals();
    new EqualsTester().addEqualityGroup(v1.asObject(), v1Copy.asObject())
        .addEqualityGroup(v2.asObject()).testEquals();
    new EqualsTester()
        .addEqualityGroup(v1.asObject().get("a").asArray(), v1Copy.asObject().get("a").asArray())
        .addEqualityGroup(v2.asObject().get("a").asArray()).testEquals();

    // Unmodifiable views compare as the values they wrap, both ways
    new EqualsTester()
        .addEqualityGroup(v1, v1Copy, unmodifiableValue(v1), unmodifiableValue(v1Copy))
        .addEqualityGroup(v2, unmodifiableValue(v2)).testEquals();
    new EqualsTester()
        .addEqualityGroup(v1.asObject(), unmodifiableObject(v1.asObject()),
            unmodifiableObject(v1Copy.asObject()), unmodifiableValue(v1).asObject())
        .addEqualityGroup(v2.asObject(), unmodifiableObject(v2.asObject())).testEquals();
    new EqualsTester()
        .addEqualityGroup(v1.asObject().get("a").asArray(),
            unmodifiableArray(v1.asObject().get("a").asArray()),
            unmodifiableValue(v1Copy).asObject().get("a").asArray())
        .addEqualityGroup(unmodifiableArray(v2.asObject().get("a").asArray())).testEquals();

    // As the value and object (or array) wrappers of one JSON object are not equal, neither are
    // their views, however the views were made
    new EqualsTester()
        .addEqualityGroup(v1, unmodifiableValue(v1), unmodifiableValue(v1.asObject()),
            unmodifiableValue(unmodifiableObject(v1.asObject())),
            unmodifiableObject(v1.asObject()).asValue())
        .addEqualityGroup(v1.asObject(), unmodifiableObject(v1.asObject()),
            unmodifiableValue(v1).asObject())
        .testEquals();
    JsonValueCore<?> a1 = v1.asObject().get("a");
    new EqualsTester()
        .addEqualityGroup(a1, unmodifiableValue(a1), unmodifiableValue(a1.asArray()),
            unmodifiableArray(a1.asArray()).asValue())
        .addEqualityGroup(a1.asArray(), unmodifiableArray(a1.asArray()),
            unmodifiableValue(a1).asArray())
        .testEquals();
  }

  @Test
  public void testViewsOfDifferentLibrariesAreNeverEqual() {
    EqualsTester tester = new EqualsTester();
    for (JsonCore<?> core : List.of(new Jackson3JsonCore(), new JacksonJsonCore(),
        new GsonJsonCore(), new OrgJsonCore(), new JakartaJsonCore())) {
      JsonValueCore<?> value = core.parse(JSON_1);
      tester.addEqualityGroup(value, unmodifiableValue(value));
    }
    tester.testEquals();
  }

  @Test
  public void testJackson3() {
    testEquality(new Jackson3JsonCore());
  }

  @Test
  public void testJackson() {
    testEquality(new JacksonJsonCore());
  }

  @Test
  public void testGson() {
    testEquality(new GsonJsonCore());
  }

  @Test
  public void testJakarta() {
    testEquality(new JakartaJsonCore());
  }

  @Test
  public void testOrgJson() {
    testEquality(new OrgJsonCore());
  }

  // org.json JSONObject and JSONArray keep the identity hashCode while their equality is
  // similar(), so the wrappers compute a hash code consistent with similar()

  static void assertEqualWithSameHash(Object a, Object b) {
    assertEquals(a, b);
    assertEquals(b, a);
    assertEquals(a.hashCode(), b.hashCode());
  }

  @Test
  public void testOrgJsonSimilarNumbersHashAlike() {
    OrgJsonObject integer = new OrgJsonObject(new JSONObject().put("a", 1).put("b", 0.1));
    OrgJsonObject other = new OrgJsonObject(
        new JSONObject().put("a", 1L).put("b", new java.math.BigDecimal("0.10")));
    OrgJsonObject floating = new OrgJsonObject(new JSONObject().put("a", 1.0).put("b", 0.1f));
    assertEqualWithSameHash(integer, other);
    assertEqualWithSameHash(integer, floating);
    assertEqualWithSameHash(new OrgJsonArray(new JSONArray().put(10).put(-0.0)),
        new OrgJsonArray(new JSONArray().put(new java.math.BigInteger("10")).put(0)));
    assertEqualWithSameHash(new OrgJsonValue(new JSONObject().put("a", new JSONArray().put(2))),
        new OrgJsonValue(new JSONObject().put("a", new JSONArray().put(2.00))));
    assertNotEquals(integer, new OrgJsonObject(new JSONObject().put("a", 1).put("b", 0.2)));
  }

  @Test
  public void testOrgJsonOtherValuesHash() {
    // JSONString values are similar if their JSON strings are equal
    JSONString js1 = () -> "\"x\"";
    JSONString js2 = () -> "\"x\"";
    assertEqualWithSameHash(new OrgJsonObject(new JSONObject().put("a", js1)),
        new OrgJsonObject(new JSONObject().put("a", js2)));

    // Strings, booleans and nulls
    assertEqualWithSameHash(
        new OrgJsonArray(new JSONArray().put("s").put(true).put(JSONObject.NULL)),
        new OrgJsonArray(new JSONArray().put("s").put(true).put(JSONObject.NULL)));

    // org.json containers reject non-finite numbers, but a value may wrap one directly
    assertEqualWithSameHash(new OrgJsonValue(Double.NaN), new OrgJsonValue(Double.NaN));
    assertEqualWithSameHash(new OrgJsonValue(Float.NEGATIVE_INFINITY),
        new OrgJsonValue(Float.NEGATIVE_INFINITY));
    assertNotEquals(new OrgJsonValue(Float.POSITIVE_INFINITY),
        new OrgJsonValue(Double.POSITIVE_INFINITY));

    // A Number which is not convertible to BigDecimal is never similar to another instance
    Number odd = new Number() {
      private static final long serialVersionUID = 1L;

      @Override
      public int intValue() {
        return 0;
      }

      @Override
      public long longValue() {
        return 0;
      }

      @Override
      public float floatValue() {
        return 0;
      }

      @Override
      public double doubleValue() {
        return 0;
      }

      @Override
      public String toString() {
        return "odd";
      }
    };
    assertEqualWithSameHash(new OrgJsonArray(new JSONArray().put((Object) odd)),
        new OrgJsonArray(new JSONArray().put((Object) odd)));
  }

}
