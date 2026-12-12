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

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.junit.jupiter.api.Test;

/**
 * The mutation API and the index checks are json-base's own layer, so every core must behave the
 * same in them.
 */
public class JsonCoreUniformityTest {

  static Map<String, JsonCore<?>> cores() {
    Map<String, JsonCore<?>> cores = new LinkedHashMap<>();
    cores.put("Jackson3", new Jackson3JsonCore());
    cores.put("Jackson", new JacksonJsonCore());
    cores.put("Gson", new GsonJsonCore());
    cores.put("OrgJson", new OrgJsonCore());
    cores.put("Jakarta", new JakartaJsonCore());
    return cores;
  }

  @Test
  public void testIndexOutOfRangeThrowsIndexOutOfBounds() {
    cores().forEach((name, core) -> {
      for (int index : new int[] {-1, 2, 4}) {
        JsonArrayCore<?> array = core.parse("[0,1]").asArray();
        assertThrows(IndexOutOfBoundsException.class, () -> array.get(index), name);
        assertThrows(IndexOutOfBoundsException.class, () -> array.remove(index), name);
        assertThrows(IndexOutOfBoundsException.class, () -> array.set(index, core.parse("9")),
            name);
        // set does not extend the array, as org.json's JSONArray#put(int, Object) does
        assertEquals("[0,1]", array.toJson(), name);
      }
    });
  }

  @Test
  public void testValuesOfAnotherLibraryAreRejected() {
    cores().forEach((name, core) -> {
      JsonValueCore<?> foreign = core instanceof GsonJsonCore ? new Jackson3JsonCore().parse("[7]")
          : new GsonJsonCore().parse("[7]");
      JsonObjectCore<?> object = core.parse("{}").asObject();
      JsonArrayCore<?> array = core.parse("[0]").asArray();
      assertThrows(ClassCastException.class, () -> object.set("a", foreign), name);
      assertThrows(ClassCastException.class, () -> array.add(foreign), name);
      assertThrows(ClassCastException.class, () -> array.set(0, foreign), name);
      // org.json used to store such a value and write it as the string "[7]"
      assertEquals("{}", object.toJson(), name);
      assertEquals("[0]", array.toJson(), name);
    });
  }

  @Test
  public void testOrgJsonValuesStillAcceptScalarsAndContainers() {
    OrgJsonArray array = new OrgJsonCore().parse("[]").asArray();
    array.add(new OrgJsonValue(new JSONArray("[1]")));
    array.add(new OrgJsonValue(new BigDecimal("1.50")));
    array.add(new OrgJsonCore().parse("null"));
    array.set(2, new OrgJsonValue("s"));
    assertEquals("[[1],1.5,\"s\"]", array.toJson());
  }

  @Test
  public void testOrgJsonAsBigIntegerOfIntegralNumbers() {
    OrgJsonArray array = new OrgJsonCore().parse("[1e2,100.0,1.0e2,1.9,-1.9,\"12\"]").asArray();
    assertEquals(BigInteger.valueOf(100), array.get(0).asBigInteger());
    assertEquals(BigInteger.valueOf(100), array.get(1).asBigInteger());
    assertEquals(BigInteger.valueOf(100), array.get(2).asBigInteger());
    // Truncated, like asInt and asLong
    assertEquals(BigInteger.ONE, array.get(3).asBigInteger());
    assertEquals(array.get(3).asLong(), array.get(3).asBigInteger().longValue());
    assertEquals(BigInteger.ONE.negate(), array.get(4).asBigInteger());
    assertEquals(BigInteger.valueOf(12), array.get(5).asBigInteger());
    assertThrows(NumberFormatException.class, () -> new OrgJsonValue("abc").asBigInteger());
  }

  static void assertEqualWithSameHash(Object a, Object b) {
    assertEquals(a, b);
    assertEquals(b, a);
    assertEquals(a.hashCode(), b.hashCode());
  }

  @Test
  public void testOrgJsonValuesEqualWhenArraysHoldingThemAre() {
    OrgJsonCore core = new OrgJsonCore();
    String[][] pairs = {{"1", "1.0"}, {"1", "1.00"}, {"0.5", "0.50"}, {"100", "1e2"},
        {"12345678901", "12345678901.0"}, {"0.1", "0.2"}, {"1", "\"1\""}, {"true", "1"}};
    for (String[] pair : pairs) {
      OrgJsonArray x = core.parse("[" + pair[0] + "]").asArray();
      OrgJsonArray y = core.parse("[" + pair[1] + "]").asArray();
      boolean similar = x.equals(y);
      assertEquals(similar, x.get(0).equals(y.get(0)), pair[0] + " vs " + pair[1]);
      assertEquals(similar, y.get(0).equals(x.get(0)), pair[1] + " vs " + pair[0]);
      if (similar) assertEquals(x.get(0).hashCode(), y.get(0).hashCode());
    }
    assertEqualWithSameHash(core.parse("[1]").asArray().get(0),
        core.parse("[1.0]").asArray().get(0));
    assertNotEquals(core.parse("[0.1]").asArray().get(0), core.parse("[0.2]").asArray().get(0));

    // Same class: compared with compareTo, as org.json does
    assertEqualWithSameHash(new OrgJsonValue(new BigDecimal("1.0")),
        new OrgJsonValue(new BigDecimal("1.00")));
    assertNotEquals(new OrgJsonValue(0.0), new OrgJsonValue(-0.0));
    // Same class that is not Comparable: compared as BigDecimal
    assertEqualWithSameHash(new OrgJsonValue(new AtomicInteger(3)),
        new OrgJsonValue(new AtomicInteger(3)));
    assertNotEquals(new OrgJsonValue(new AtomicInteger(3)), new OrgJsonValue(new AtomicInteger(4)));

    // Non-finite numbers equal only equal ones
    assertNotEquals(new OrgJsonValue(Double.NaN), new OrgJsonValue(1.0));
    assertNotEquals(new OrgJsonValue(1.0), new OrgJsonValue(Double.POSITIVE_INFINITY));
    assertEqualWithSameHash(new OrgJsonValue(Double.NaN), new OrgJsonValue(Double.NaN));

    // A Number with no BigDecimal form equals only an equal one
    Number odd = new Odd();
    assertEqualWithSameHash(new OrgJsonValue(odd), new OrgJsonValue(odd));
    assertNotEquals(new OrgJsonValue(odd), new OrgJsonValue(new Odd()));
  }

  static final class Odd extends Number {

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

  }

}
