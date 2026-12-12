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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Checks the contract in {@link JsonValueCore}: a change made through a wrapper handed out by
 * {@code asObject()}, {@code asArray()}, {@code get}, iteration or {@code asValue()} shows in its
 * parent and its root, on every core.
 */
public class JsonCoreNestedMutationTest {

  private static final Map<String, JsonCore<?>> CORES = new LinkedHashMap<>();
  static {
    CORES.put("Jackson3", new Jackson3JsonCore());
    CORES.put("Jackson", new JacksonJsonCore());
    CORES.put("Gson", new GsonJsonCore());
    CORES.put("OrgJson", new OrgJsonCore());
    CORES.put("Jakarta", new JakartaJsonCore());
  }

  @Test
  public void testSetThroughAsObjectOfRoot() {
    CORES.forEach((name, core) -> {
      JsonValueCore<?> root = core.parse("{}");
      root.asObject().set("a", core.parse("1"));
      assertEquals("{\"a\":1}", root.toJson(), name);
    });
  }

  @Test
  public void testChangeChildAfterSettingIt() {
    CORES.forEach((name, core) -> {
      JsonValueCore<?> root = core.parse("{}");
      JsonObjectCore<?> rootObject = root.asObject();
      JsonObjectCore<?> child = core.parse("{}").asObject();
      rootObject.set("c", child);
      child.set("x", core.parse("1"));
      assertEquals("{\"c\":{\"x\":1}}", rootObject.toJson(), name);
      assertEquals("{\"c\":{\"x\":1}}", root.toJson(), name);
    });
  }

  @Test
  public void testChangeChildValueAfterSettingIt() {
    CORES.forEach((name, core) -> {
      JsonObjectCore<?> root = core.parse("{}").asObject();
      JsonValueCore<?> child = core.parse("[]");
      root.set("c", child);
      child.asArray().add(core.parse("1"));
      assertEquals("{\"c\":[1]}", root.toJson(), name);
    });
  }

  @Test
  public void testChangeThroughWrapperTakenBeforeSettingItsValue() {
    CORES.forEach((name, core) -> {
      JsonObjectCore<?> root = core.parse("{}").asObject();
      JsonValueCore<?> child = core.parse("{}");
      JsonObjectCore<?> childObject = child.asObject();
      root.set("c", child);
      childObject.set("x", core.parse("1"));
      assertEquals("{\"c\":{\"x\":1}}", root.toJson(), name);
    });
  }

  @Test
  public void testSetThroughGetOfChild() {
    CORES.forEach((name, core) -> {
      JsonValueCore<?> root = core.parse("{\"c\":{}}");
      root.asObject().get("c").asObject().set("x", core.parse("1"));
      assertEquals("{\"c\":{\"x\":1}}", root.toJson(), name);
    });
  }

  @Test
  public void testTwoSeparateAsArrayCalls() {
    CORES.forEach((name, core) -> {
      JsonValueCore<?> root = core.parse("{\"c\":[]}");
      JsonValueCore<?> array = root.asObject().get("c");
      array.asArray().add(core.parse("null"));
      array.asArray().set(0, core.parse("1"));
      assertEquals("{\"c\":[1]}", root.toJson(), name);
    });
  }

  @Test
  public void testChangeThroughIteration() {
    CORES.forEach((name, core) -> {
      JsonValueCore<?> root = core.parse("{\"o\":{},\"a\":[[]]}");
      for (Map.Entry<String, ?> member : root.asObject()) {
        JsonValueCore<?> value = (JsonValueCore<?>) member.getValue();
        if (value.isObject()) value.asObject().set("x", core.parse("1"));
      }
      for (JsonValueCore<?> element : root.asObject().get("a").asArray()) {
        element.asArray().add(core.parse("2"));
      }
      assertEquals(Map.of("o", Map.of("x", 1), "a", List.of(List.of(2))),
          JsonValueUtils.toObject(root), name);
    });
  }

  @Test
  public void testChangeThroughAsValue() {
    CORES.forEach((name, core) -> {
      JsonObjectCore<?> root = core.parse("{\"c\":{}}").asObject();
      root.get("c").asObject().asValue().asObject().set("x", core.parse("1"));
      assertEquals("{\"c\":{\"x\":1}}", root.toJson(), name);
    });
  }

  @Test
  public void testOneChildInTwoParents() {
    CORES.forEach((name, core) -> {
      JsonObjectCore<?> root = core.parse("{\"a\":{},\"b\":[]}").asObject();
      JsonObjectCore<?> child = core.parse("{}").asObject();
      root.get("a").asObject().set("c", child);
      root.get("b").asArray().add(child);
      child.set("x", core.parse("1"));
      assertEquals(Map.of("a", Map.of("c", Map.of("x", 1)), "b", List.of(Map.of("x", 1))),
          JsonValueUtils.toObject(root), name);
    });
  }

  @Test
  public void testRemovedChildIsDetached() {
    CORES.forEach((name, core) -> {
      JsonObjectCore<?> root = core.parse("{\"a\":[{}]}").asObject();
      JsonValueCore<?> removed = root.get("a").asArray().remove(0);
      removed.asObject().set("x", core.parse("1"));
      assertEquals("{\"x\":1}", removed.toJson(), name);
      assertEquals("{\"a\":[]}", root.toJson(), name);
    });
  }

  /**
   * Runs the same random script of reads and changes on every core and compares the written data
   * after every step. Now and then each core's data is also read from the tree itself and compared
   * with its written form, so a written form that lags behind the changes shows up.
   */
  @Test
  public void testRandomChangesGiveTheSameDataOnEveryCore() {
    for (int seed = 0; seed < 300; seed++) {
      List<Object> expected = runScript(CORES.get("Jackson3"), seed);
      for (Map.Entry<String, JsonCore<?>> entry : CORES.entrySet()) {
        List<Object> actual = runScript(entry.getValue(), seed);
        boolean ordered = !entry.getKey().equals("OrgJson");
        for (int step = 0; step < expected.size(); step++) {
          Object e = expected.get(step), a = actual.get(step);
          assertTrue(sameData(e, a, ordered), entry.getKey() + " seed " + seed + " step " + step
              + "\n  expected: " + e + "\n  actual:   " + a);
        }
      }
    }
  }

  private static List<Object> runScript(JsonCore<?> core, int seed) {
    Random random = new Random(seed);
    // Parsed nested containers exercise the first hand-out of a container that was never changed
    JsonValueCore<?> root = core.parse(ROOTS[random.nextInt(ROOTS.length)]);
    List<JsonValueCore<?>> handles = new ArrayList<>();
    handles.add(root);
    List<Object> steps = new ArrayList<>();

    for (int step = 0; step < 60; step++) {
      JsonValueCore<?> handle = handles.get(random.nextInt(handles.size()));
      if (handle.isObject()) {
        changeObject(core, random, handle.asObject(), handles);
      } else if (handle.isArray()) {
        changeArray(core, random, handle.asArray(), handles);
      }

      // Observed through the written form, which leaves the lazy state of the tree alone; reading
      // the tree itself hands out, and so converts, every container, so it runs only now and then
      Object written = JsonValueUtils.toObject(core.parse(root.toJson()));
      if (random.nextInt(4) == 0) {
        Object data = JsonValueUtils.toObject(root);
        assertTrue(sameData(data, written, true), "written form lags: " + root.toJson());
      }
      steps.add(written);
    }
    return steps;
  }

  private static void changeObject(JsonCore<?> core, Random random, JsonObjectCore<?> object,
      List<JsonValueCore<?>> handles) {
    String key = "k" + random.nextInt(4);
    // Sorted, so the choice does not depend on the member order of the core
    List<String> names = new ArrayList<>(new TreeSet<>(toList(object.names())));
    switch (random.nextInt(7)) {
      case 0, 1 -> object.set(key, scalar(core, random));
      case 2 -> {
        JsonValueCore<?> child = freshContainer(core, random);
        object.set(key, child);
        handles.add(child);
      }
      case 3 -> object.remove(key);
      case 4 -> {
        if (!names.isEmpty()) {
          handles.add(object.get(names.get(random.nextInt(names.size()))));
        }
      }
      case 5 -> {
        // Added by name, so the handles do not depend on the member order of the core
        Map<String, JsonValueCore<?>> iterated = new java.util.TreeMap<>();
        object.forEach(member -> iterated.put(member.getKey(), member.getValue()));
        handles.addAll(iterated.values());
      }
      default -> handles.add(object.asValue());
    }
  }

  private static void changeArray(JsonCore<?> core, Random random, JsonArrayCore<?> array,
      List<JsonValueCore<?>> handles) {
    int size = array.size();
    switch (random.nextInt(7)) {
      case 0 -> array.add(scalar(core, random));
      case 1 -> {
        JsonValueCore<?> child = freshContainer(core, random);
        array.add(child);
        handles.add(child);
      }
      case 2 -> {
        if (size > 0) array.set(random.nextInt(size), scalar(core, random));
      }
      case 3 -> {
        if (size > 0) handles.add(array.remove(random.nextInt(size)));
      }
      case 4 -> {
        if (size > 0) handles.add(array.get(random.nextInt(size)));
      }
      case 5 -> array.forEach(handles::add);
      default -> {
        if (size > 0) {
          JsonValueCore<?> child = freshContainer(core, random);
          array.set(random.nextInt(size), child);
          handles.add(child);
        }
      }
    }
  }

  private static final String[] ROOTS = {"{}", "[]", "{\"k0\":{\"k1\":[1,{\"k2\":[]}]},\"k3\":[[],{}]}",
      "[{\"k0\":[{}]},[[1],{\"k1\":{}}]]"};

  private static JsonValueCore<?> scalar(JsonCore<?> core, Random random) {
    return core.parse(new String[] {"1", "2.5", "\"s\"", "true", "null"}[random.nextInt(5)]);
  }

  // A newly parsed container: putting only these into parents keeps the tree free of cycles
  private static JsonValueCore<?> freshContainer(JsonCore<?> core, Random random) {
    return switch (random.nextInt(6)) {
      case 0 -> core.parse("{}");
      case 1 -> core.parse("[]");
      case 2 -> core.parse("{}").asObject();
      case 3 -> core.parse("[]").asArray();
      case 4 -> core.parse("{\"k0\":{\"k1\":[]},\"k2\":[{}]}");
      default -> core.parse("[[{}],{\"k0\":[]}]").asArray();
    };
  }

  private static <T> List<T> toList(Iterator<T> iterator) {
    List<T> list = new ArrayList<>();
    iterator.forEachRemaining(list::add);
    return list;
  }

  private static boolean sameData(Object expected, Object actual, boolean ordered) {
    if (expected instanceof Number e && actual instanceof Number a) {
      return new BigDecimal(e.toString()).compareTo(new BigDecimal(a.toString())) == 0;
    }
    if (expected instanceof Map<?, ?> e && actual instanceof Map<?, ?> a) {
      if (ordered ? !new ArrayList<>(e.keySet()).equals(new ArrayList<>(a.keySet()))
          : !new HashSet<>(e.keySet()).equals(new HashSet<>(a.keySet()))) {
        return false;
      }
      for (Object key : e.keySet()) {
        if (!sameData(e.get(key), a.get(key), ordered)) return false;
      }
      return true;
    }
    if (expected instanceof List<?> e && actual instanceof List<?> a) {
      if (e.size() != a.size()) return false;
      for (int i = 0; i < e.size(); i++) {
        if (!sameData(e.get(i), a.get(i), ordered)) return false;
      }
      return true;
    }
    return expected == null ? actual == null : expected.equals(actual);
  }

}
