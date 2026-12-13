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
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * The unmodifiable views made by {@link JsonValueUtils}: they read the same as the values they wrap,
 * on every core, and hand out nothing that can change the data.
 */
public class UnmodifiableJsonTest {

  static final String JSON = "{\"str\":\"s\",\"int\":1,\"long\":12345678901,"
      + "\"big\":123456789012345678901234567890,\"dec\":1.5,\"exp\":1e2,\"bool\":true,\"nul\":null,"
      + "\"obj\":{\"a\":[1,{\"b\":2}],\"e\":{}},\"arr\":[\"x\",[],{},false]}";

  static List<JsonCore<?>> cores() {
    return List.of(new Jackson3JsonCore(), new JacksonJsonCore(), new GsonJsonCore(),
        new OrgJsonCore(), new JakartaJsonCore());
  }

  /**
   * Returns an implementation of given interface, from outside this library, that delegates to
   * given target except for asValue, which returns the implementation itself, and the methods
   * named in overrides.
   */
  @SuppressWarnings("unchecked")
  static <T> T foreign(Class<T> type, Object target, Map<String, Object> overrides) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
        (proxy, method, args) -> {
          if (overrides.containsKey(method.getName())) return overrides.get(method.getName());
          // A value is its own value wrapper, as in the implementations of this library
          if (method.getName().equals("asValue")) return proxy;
          try {
            return method.invoke(target, args);
          } catch (InvocationTargetException e) {
            throw e.getCause();
          }
        });
  }

  // Every read of JsonValueBase, as an outcome to compare: the result, the JSON of a returned
  // value, or the class of the exception thrown
  static final Map<String, Function<JsonValueBase<?>, Object>> READS = new LinkedHashMap<>();
  static {
    READS.put("isObject", JsonValueBase::isObject);
    READS.put("isArray", JsonValueBase::isArray);
    READS.put("isString", JsonValueBase::isString);
    READS.put("isBoolean", JsonValueBase::isBoolean);
    READS.put("isNumber", JsonValueBase::isNumber);
    READS.put("isNull", JsonValueBase::isNull);
    READS.put("asString", JsonValueBase::asString);
    READS.put("asBoolean", JsonValueBase::asBoolean);
    READS.put("asInt", JsonValueBase::asInt);
    READS.put("asLong", JsonValueBase::asLong);
    READS.put("asBigInteger", JsonValueBase::asBigInteger);
    READS.put("asDouble", JsonValueBase::asDouble);
    READS.put("asBigDecimal", JsonValueBase::asBigDecimal);
    READS.put("asNumber", JsonValueBase::asNumber);
    READS.put("asNull", JsonValueBase::asNull);
    READS.put("asObject", v -> v.asObject().toJson());
    READS.put("asArray", v -> v.asArray().toJson());
    READS.put("asValue", v -> v.asValue().toJson());
    READS.put("toJson", JsonValueBase::toJson);
    READS.put("toString", Object::toString);
    READS.put("hashCode", Object::hashCode);
  }

  static Object outcome(Function<JsonValueBase<?>, Object> read, JsonValueBase<?> value) {
    try {
      return read.apply(value);
    } catch (RuntimeException e) {
      return e.getClass();
    }
  }

  static boolean isView(Object o) {
    return o instanceof UnmodifiableJsonValue || o instanceof UnmodifiableJsonObject
        || o instanceof UnmodifiableJsonArray;
  }

  static void assertView(Object o) {
    assertTrue(isView(o), () -> o.getClass().getName());
    assertFalse(o instanceof JsonSource);
  }

  static void assertSameOutcomes(JsonValueBase<?> original, JsonValueBase<?> view) {
    assertView(view);
    READS.forEach((name, read) -> assertEquals(outcome(read, original), outcome(read, view), name));
    if (view.isObject()) assertView(view.asObject());
    if (view.isArray()) assertView(view.asArray());
    assertView(view.asValue());
  }

  static List<Object> list(Iterator<?> iterator) {
    List<Object> list = new ArrayList<>();
    iterator.forEachRemaining(list::add);
    return list;
  }

  // Compares a view with the value it wraps, through every value the view hands out
  static void assertReadsSame(JsonValueBase<?> original, JsonValueBase<?> view) {
    assertSameOutcomes(original, view);
    if (original.isObject()) {
      JsonObjectBase<?> object = original.asObject();
      JsonObjectBase<?> objectView = view.asObject();
      assertSameOutcomes(object, objectView);
      assertSame(objectView, objectView.asObject());
      assertEquals(object.size(), objectView.size());
      assertEquals(object.isEmpty(), objectView.isEmpty());
      assertEquals(object.toMap(), objectView.toMap());
      assertEquals(list(object.names()), list(objectView.names()));
      assertFalse(objectView.contains("missing"));
      assertNull(objectView.get("missing"));
      for (Entry<String, ? extends JsonValueBase<?>> member : objectView) {
        assertTrue(objectView.contains(member.getKey()));
        assertReadsSame(object.get(member.getKey()), member.getValue());
        assertReadsSame(object.get(member.getKey()), objectView.get(member.getKey()));
      }
    }
    if (original.isArray()) {
      JsonArrayBase<?> array = original.asArray();
      JsonArrayBase<?> arrayView = view.asArray();
      assertSameOutcomes(array, arrayView);
      assertSame(arrayView, arrayView.asArray());
      assertEquals(array.size(), arrayView.size());
      assertEquals(array.isEmpty(), arrayView.isEmpty());
      assertEquals(array.toList(), arrayView.toList());
      int i = 0;
      for (JsonValueBase<?> element : arrayView) {
        assertReadsSame(array.get(i), element);
        assertReadsSame(array.get(i), arrayView.get(i));
        i++;
      }
      assertEquals(array.size(), i);
    }
  }

  @Test
  public void testIsUnmodifiable() {
    for (JsonCore<?> core : cores()) {
      JsonValueCore<?> value = core.parse(JSON);
      JsonObjectCore<?> object = value.asObject();
      JsonArrayCore<?> array = object.get("arr").asArray();
      assertTrue(JsonValueUtils.isUnmodifiable(unmodifiableValue(value)));
      assertTrue(JsonValueUtils.isUnmodifiable(unmodifiableObject(object)));
      assertTrue(JsonValueUtils.isUnmodifiable(unmodifiableArray(array)));
      // Values handed out by a view are views too
      assertTrue(JsonValueUtils.isUnmodifiable(unmodifiableObject(object).get("arr")));
      assertTrue(JsonValueUtils.isUnmodifiable(unmodifiableValue(value).asObject()));
      assertFalse(JsonValueUtils.isUnmodifiable(value));
      assertFalse(JsonValueUtils.isUnmodifiable(object));
      assertFalse(JsonValueUtils.isUnmodifiable(array));
    }
    assertFalse(JsonValueUtils.isUnmodifiable(null));
    assertFalse(JsonValueUtils.isUnmodifiable("{}"));
  }

  // A JsonValueBase of another implementation holding a string, whose equals lets a view decide as
  // the javadoc of JsonValueUtils#isUnmodifiable shows
  static JsonValueBase<?> thirdParty(String s) {
    return (JsonValueBase<?>) Proxy.newProxyInstance(JsonValueBase.class.getClassLoader(),
        new Class<?>[] {JsonValueBase.class}, (proxy, method, args) -> switch (method.getName()) {
          case "isString" -> true;
          case "asString", "toJson", "toString" -> s;
          case "asValue" -> proxy;
          case "hashCode" -> s.hashCode();
          case "equals" -> {
            Object o = args[0];
            if (JsonValueUtils.isUnmodifiable(o)) yield o.equals(proxy);
            yield o instanceof JsonValueBase<?> v && Proxy.isProxyClass(o.getClass())
                && s.equals(v.asString());
          }
          default -> false;
        });
  }

  @Test
  public void testAnotherImplementationLettingViewsDecideIsSymmetric() {
    JsonValueBase<?> value = thirdParty("v");
    JsonValueBase<?> same = thirdParty("v");
    UnmodifiableJsonValue view = unmodifiableValue(value);
    assertEquals(view, same);
    assertEquals(same, view);
    assertEquals(view.hashCode(), same.hashCode());
    assertNotEquals(thirdParty("w"), view);
    assertNotEquals(view, thirdParty("w"));
  }

  @Test
  public void testViewsReadTheSame() {
    for (JsonCore<?> core : cores()) {
      JsonValueCore<?> value = core.parse(JSON);
      assertReadsSame(value, unmodifiableValue(value));
      assertReadsSame(value.asObject(), unmodifiableObject(value.asObject()));
      JsonArrayCore<?> array = value.asObject().get("arr").asArray();
      assertReadsSame(array, unmodifiableArray(array));
    }
  }

  @Test
  public void testNonFiniteNumbersReadTheSame() {
    // Jackson reads 1e400 as a non-finite double, which asNumber returns as Double Infinity
    JsonValueCore<?> value = new Jackson3JsonCore().parse("[1e400]");
    assertEquals(Double.POSITIVE_INFINITY, unmodifiableValue(value).asArray().get(0).asNumber());
    assertEquals(value.asArray().toList(), unmodifiableValue(value).asArray().toList());
  }

  @Test
  public void testIteratorsCannotRemove() {
    for (JsonCore<?> core : cores()) {
      UnmodifiableJsonValue view = unmodifiableValue(core.parse(JSON));
      for (Iterator<?> iterator : List.of(view.asObject().names(), view.asObject().iterator(),
          view.asObject().get("arr").asArray().iterator())) {
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
      }
      assertEquals(10, view.asObject().size());
      assertEquals(4, view.asObject().get("arr").asArray().size());
    }
  }

  @Test
  public void testIteratorEntriesCannotBeSet() {
    UnmodifiableJsonValue view = unmodifiableValue(new GsonJsonCore().parse(JSON));
    Entry<String, UnmodifiableJsonValue> member = view.asObject().iterator().next();
    assertThrows(UnsupportedOperationException.class, () -> member.setValue(member.getValue()));
  }

  @Test
  public void testChangesThroughTheWrappedValueShow() {
    for (JsonCore<?> core : cores()) {
      JsonValueCore<?> value = core.parse(JSON);
      UnmodifiableJsonValue view = unmodifiableValue(value);
      UnmodifiableJsonObject nested = view.asObject().get("obj").asObject();
      value.asObject().get("obj").asObject().set("z", core.parse("[1]"));
      value.asObject().remove("str");
      assertEquals(1, nested.get("z").asArray().get(0).asInt());
      assertFalse(view.asObject().contains("str"));
    }
  }

  @Test
  public void testViewsAreNotWrappedTwice() {
    JsonValueCore<?> value = new GsonJsonCore().parse(JSON);
    UnmodifiableJsonValue view = unmodifiableValue(value);
    UnmodifiableJsonObject objectView = unmodifiableObject(value.asObject());
    UnmodifiableJsonArray arrayView = unmodifiableArray(value.asObject().get("arr").asArray());
    assertSame(view, unmodifiableValue(view));
    assertSame(view, view.asValue());
    assertSame(objectView, unmodifiableObject(objectView));
    assertSame(arrayView, unmodifiableArray(arrayView));

    // A value view of an object or array view wraps the value wrapper of it, not a view
    assertEquals(value, unmodifiableValue(objectView).jsonValue);
    assertFalse(isView(unmodifiableValue(objectView).jsonValue));
    assertEquals(arrayView.jsonArray.asValue(), unmodifiableValue(arrayView).jsonValue);
    assertFalse(isView(unmodifiableValue(arrayView).jsonValue));
  }

  @Test
  public void testNullIsRejected() {
    assertThrows(NullPointerException.class, () -> unmodifiableValue(null));
    assertThrows(NullPointerException.class, () -> unmodifiableObject(null));
    assertThrows(NullPointerException.class, () -> unmodifiableArray(null));
  }

  @Test
  public void testViewsOfForeignImplementations() {
    // An object that is also an array, an array that is also an object, and both also scalars, from
    // outside this library: no JSON library here makes such values, but a view hands out whatever
    // the wrapped value returns
    JsonValueCore<?> value = new GsonJsonCore().parse(JSON);
    JsonArrayCore<?> array = value.asObject().get("arr").asArray();
    Map<String, Object> scalars = Map.of("asString", "s", "asBoolean", true, "asInt", 1, "asLong",
        2L, "asBigInteger", BigInteger.TEN, "asDouble", 1.5, "asBigDecimal", BigDecimal.ONE,
        "asNumber", 3);
    Map<String, Object> objectOverrides = new HashMap<>(scalars);
    objectOverrides.put("asArray", array);
    Map<String, Object> arrayOverrides = new HashMap<>(scalars);
    arrayOverrides.put("asObject", value.asObject());
    JsonObjectBase<?> object = foreign(JsonObjectBase.class, value.asObject(), objectOverrides);
    JsonArrayBase<?> arrayWithObject = foreign(JsonArrayBase.class, array, arrayOverrides);

    assertEquals(array.toJson(), unmodifiableObject(object).asArray().toJson());
    assertView(unmodifiableObject(object).asArray());
    assertEquals(value.toJson(), unmodifiableArray(arrayWithObject).asObject().toJson());
    assertView(unmodifiableArray(arrayWithObject).asObject());
    for (JsonValueBase<?> view : List.of(unmodifiableObject(object),
        unmodifiableArray(arrayWithObject))) {
      assertEquals("s", view.asString());
      assertTrue(view.asBoolean());
      assertEquals(1, view.asInt());
      assertEquals(2L, view.asLong());
      assertEquals(BigInteger.TEN, view.asBigInteger());
      assertEquals(1.5, view.asDouble());
      assertEquals(BigDecimal.ONE, view.asBigDecimal());
      assertEquals(3, view.asNumber());
    }
  }

}
