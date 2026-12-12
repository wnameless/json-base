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
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.stream.JsonGenerator;

/**
 * The changeable nodes behind the Jakarta wrappers: which Jakarta instances {@code getSource()}
 * returns, and the Jakarta-only consequences of a change.
 */
public class JakartaJsonNodeTest {

  private static final String JSON = "{\"a\":{\"x\":1},\"b\":{\"y\":2},\"c\":[{\"z\":3},[4]]}";

  private final JakartaJsonCore core = new JakartaJsonCore();

  private static JsonObject read(String json) {
    return Json.createReader(new StringReader(json)).readObject();
  }

  @Test
  public void testReadingKeepsTheSource() {
    JsonObject source = read(JSON);
    JakartaJsonValue value = new JakartaJsonValue(source);

    // Every container is handed out, so every one becomes a node, but nothing changes
    assertEquals(Map.of("a", Map.of("x", 1), "b", Map.of("y", 2), "c",
        java.util.List.of(Map.of("z", 3), java.util.List.of(4))), JsonValueUtils.toObject(value));
    value.asObject().get("c").asArray().get(1).asArray().get(0);

    assertSame(source, value.getSource());
    assertSame(source, value.asObject().getSource());
    assertSame(source.get("c"), value.asObject().get("c").getSource());
  }

  @Test
  public void testChangeRebuildsOnlyTheChangedPath() {
    JsonObject source = read(JSON);
    JakartaJsonValue value = new JakartaJsonValue(source);
    JakartaJsonArray c = value.asObject().get("c").asArray();
    c.get(0);
    c.get(1);

    value.asObject().get("a").asObject().set("x", core.parse("9"));
    JsonObject changed = (JsonObject) value.getSource();
    assertNotSame(source, changed);
    assertEquals(read("{\"a\":{\"x\":9},\"b\":{\"y\":2},\"c\":[{\"z\":3},[4]]}"), changed);
    assertSame(changed, value.getSource());
    assertSame(source.get("b"), changed.get("b"));
    assertSame(source.get("c"), changed.get("c"));

    c.get(0).asObject().set("z", core.parse("8"));
    JsonObject changedAgain = (JsonObject) value.getSource();
    assertNotSame(changed, changedAgain);
    assertSame(changed.get("a"), changedAgain.get("a"));
    assertSame(source.get("b"), changedAgain.get("b"));
    JsonArray newC = changedAgain.getJsonArray("c");
    assertSame(source.getJsonArray("c").get(1), newC.get(1));
    assertSame(newC, c.getSource());
  }

  @Test
  public void testEqualsAndHashCodeFollowChanges() {
    JakartaJsonObject object = core.parse("{\"a\":[]}").asObject();
    JakartaJsonValue same = core.parse("{\"a\":[1]}");
    assertNotEquals(same.asObject(), object);

    object.get("a").asArray().add(core.parse("1"));
    assertEquals(same.asObject(), object);
    assertEquals(same.asObject().hashCode(), object.hashCode());
    assertEquals(same, object.asValue());
    assertEquals(same.hashCode(), object.asValue().hashCode());
    assertEquals(same.asObject().get("a").asArray(), object.get("a").asArray());
    assertEquals(same.asObject().get("a").asArray().hashCode(),
        object.get("a").asArray().hashCode());
  }

  @Test
  public void testSeparateWrappersOfOneJakartaValueDoNotShare() {
    JsonObject source = read("{}");
    JakartaJsonObject first = new JakartaJsonObject(source);
    JakartaJsonObject second = new JakartaJsonObject(source);
    first.set("a", core.parse("1"));
    assertEquals("{\"a\":1}", first.toJson());
    assertEquals("{}", second.toJson());
    assertSame(source, second.getSource());
  }

  @Test
  public void testNamesCannotChangeTheObject() {
    JakartaJsonObject object = core.parse("{\"a\":1}").asObject();
    Iterator<String> names = object.names();
    names.next();
    assertThrows(UnsupportedOperationException.class, names::remove);

    object.set("b", core.parse("2"));
    Iterator<String> changedNames = object.names();
    changedNames.next();
    assertThrows(UnsupportedOperationException.class, changedNames::remove);
    assertEquals("{\"a\":1,\"b\":2}", object.toJson());

    Iterator<Map.Entry<String, JakartaJsonValue>> members = object.iterator();
    members.next();
    assertThrows(UnsupportedOperationException.class, members::remove);
    Iterator<JakartaJsonValue> elements = core.parse("[1]").asArray().iterator();
    elements.next();
    assertThrows(UnsupportedOperationException.class, elements::remove);
  }

  @Test
  public void testRemove() {
    JakartaJsonObject object = core.parse("{\"a\":1}").asObject();
    assertFalse(object.remove("b"));
    assertEquals("{\"a\":1}", object.toJson());
    assertTrue(object.remove("a"));
    assertEquals("{}", object.toJson());

    JakartaJsonArray array = core.parse("[[1],2]").asArray();
    JakartaJsonValue removed = array.remove(0);
    assertEquals("[2]", array.toJson());
    removed.asArray().add(core.parse("3"));
    assertEquals("[1,3]", removed.toJson());
    assertThrows(IndexOutOfBoundsException.class, () -> array.remove(5));
    assertEquals("[2]", array.toJson());
  }

  @Test
  public void testInvalidArguments() {
    JakartaJsonObject object = core.parse("{}").asObject();
    JakartaJsonArray array = core.parse("[]").asArray();
    JakartaJsonValue one = core.parse("1");

    assertThrows(NullPointerException.class, () -> object.set(null, one));
    assertThrows(NullPointerException.class, () -> object.remove(null));
    assertThrows(NullPointerException.class, () -> object.set("a", null));
    assertThrows(NullPointerException.class, () -> object.set("a", () -> null));
    assertThrows(NullPointerException.class, () -> array.add(null));
    assertThrows(ClassCastException.class, () -> object.set("a", new GsonJsonCore().parse("1")));
    assertThrows(ClassCastException.class, () -> array.add(new GsonJsonCore().parse("1")));
    assertThrows(IndexOutOfBoundsException.class, () -> array.set(0, one));
    assertEquals("{}", object.toJson());
    assertEquals("[]", array.toJson());

    // Any JsonSource of a Jakarta value is accepted
    object.set("a", () -> Json.createValue(1));
    assertEquals("{\"a\":1}", object.toJson());
  }

  @Test
  public void testTypeChecksOnHandedOutContainers() {
    JakartaJsonValue object = core.parse("{}");
    object.asObject();
    assertTrue(object.isObject());
    assertFalse(object.isArray());
    assertFalse(object.isString());
    assertFalse(object.isBoolean());
    assertFalse(object.isNumber());
    assertFalse(object.isNull());
    assertThrows(ClassCastException.class, () -> object.asArray());
    assertThrows(ClassCastException.class, () -> object.asString());
    assertThrows(ClassCastException.class, () -> object.asInt());
    assertThrows(UnsupportedOperationException.class, () -> object.asBoolean());

    JakartaJsonValue array = core.parse("[]");
    array.asArray();
    assertTrue(array.isArray());
    assertFalse(array.isObject());
    assertThrows(ClassCastException.class, () -> array.asObject());
  }

  @Test
  public void testReaderConfigIsLostAfterAChange() {
    JakartaJsonCore pretty =
        new JakartaJsonCore(Json.createReaderFactory(Map.of(JsonGenerator.PRETTY_PRINTING, true)));
    JakartaJsonValue value = pretty.parse("{\"a\":{\"b\":1},\"c\":2}");
    assertTrue(value.toJson().contains("\n"), value.toJson());

    value.asObject().get("a").asObject().get("b");
    assertTrue(value.toJson().contains("\n"), "reading keeps the config");

    value.asObject().get("a").asObject().set("b", pretty.parse("3"));
    assertEquals("{\"a\":{\"b\":3},\"c\":2}", value.toJson());
  }


  @Test
  public void testConcurrentReads() throws Exception {
    StringBuilder json = new StringBuilder("{\"list\":[");
    for (int i = 0; i < 100; i++) json.append(i == 0 ? "" : ",").append("{\"v\":").append(i).append('}');
    json.append(']');
    for (int i = 0; i < 100; i++) json.append(",\"k").append(i).append("\":{\"v\":").append(i).append('}');
    JsonObject source = read(json.append('}').toString());
    Map<String, Object> expected = JsonValueUtils.toMap(new JakartaJsonValue(source).asObject());

    int threads = 4;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    try {
      for (int round = 0; round < 300; round++) {
        // Threads first read one fresh tree at the same moment, so they create its nodes together
        JakartaJsonValue shared = new JakartaJsonValue(source);
        String key = "k" + round % 100;
        int index = round % 100;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<List<JakartaJsonObject>>> reads = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
          reads.add(pool.submit(() -> {
            ready.countDown();
            go.await();
            JakartaJsonObject root = shared.asObject();
            List<JakartaJsonObject> members = List.of(root.get(key).asObject(),
                root.get("list").asArray().get(index).asObject());
            assertEquals(expected, root.toMap());
            return members;
          }));
        }
        ready.await();
        go.countDown();

        List<List<JakartaJsonObject>> members = new ArrayList<>();
        for (Future<List<JakartaJsonObject>> read : reads) members.add(read.get());

        // Then each thread's wrappers, changed one at a time, still change the shared tree
        for (int t = 0; t < threads; t++) {
          for (JakartaJsonObject member : members.get(t)) member.set("t" + t, core.parse("1"));
        }
        JakartaJsonObject root = shared.asObject();
        for (JakartaJsonObject member : List.of(root.get(key).asObject(),
            root.get("list").asArray().get(index).asObject())) {
          for (int t = 0; t < threads; t++) assertTrue(member.contains("t" + t));
        }
      }
    } finally {
      pool.shutdownNow();
    }
  }

}
