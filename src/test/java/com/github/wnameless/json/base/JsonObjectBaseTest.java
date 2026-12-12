/*
 *
 * Copyright 2020 Wei-Ming Wu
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Iterators;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import jakarta.json.Json;
import jakarta.json.JsonValue;

public class JsonObjectBaseTest {

  String str = "text";
  int i = 123;
  long l = 1234567890123456789L;
  double d = 45.67;
  boolean bool = true;
  byte[] bytes = "123".getBytes(StandardCharsets.UTF_8);
  Object obj = null;
  BigInteger bi = new BigInteger("1234567890123456789012345678901234567890");
  BigDecimal bd = new BigDecimal("45.678912367891236789123678912367891236789123");

  JsonPOJO jo = new JsonPOJO() {
    {
      setStr(str);
      setNum(new ArrayList<Number>() {
        private static final long serialVersionUID = 1L;
        {
          add(i);
          add(l);
          add(d);
          add(bi);
          add(bd);
        }
      });
      setBool(bool);
      setBytes(bytes);
      setObj(obj);
    }
  };

  JsonObjectBase<GsonJsonValue> gsonObj;
  JsonObjectBase<JacksonJsonValue> jacksonObj;
  JsonObjectBase<Jackson3JsonValue> jackson3Obj;
  JsonObjectBase<OrgJsonValue> orgObj;
  JsonObjectBase<JakartaJsonValue> jakartaObj;

  @BeforeEach
  public void init() {
    Gson gson = new GsonBuilder().serializeNulls().create();
    JsonElement jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    gsonObj = new GsonJsonValue(jsonElement).asObject();

    JsonNode jsonNode = new ObjectMapper().valueToTree(jo);
    jacksonObj = new JacksonJsonValue(jsonNode).asObject();

    tools.jackson.databind.JsonNode j3JsonNode =
        new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    jackson3Obj = new Jackson3JsonValue(j3JsonNode).asObject();

    jo.setObj(JSONObject.NULL);
    orgObj = new OrgJsonValue(new JSONObject(jo)).asObject();

    jakartaObj = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", bool).add("obj", JsonValue.NULL).build()).asObject();
  }

  @Test
  public void testNames() {
    assertArrayEquals(new String[] {"str", "num", "bool", "bytes", "obj"},
        Iterators.toArray(gsonObj.names(), String.class));

    assertArrayEquals(new String[] {"str", "num", "bool", "bytes", "obj"},
        Iterators.toArray(jacksonObj.names(), String.class));

    assertArrayEquals(new String[] {"str", "num", "bool", "bytes", "obj"},
        Iterators.toArray(jackson3Obj.names(), String.class));

    assertEquals(new HashSet<>(Arrays.asList(new String[] {"str", "num", "bool", "bytes", "obj"})),
        new HashSet<>(Arrays.asList(Iterators.toArray(orgObj.names(), String.class))));

    assertArrayEquals(new String[] {"str", "num", "bool", "obj"},
        Iterators.toArray(jakartaObj.names(), String.class));
  }

  @Test
  public void testNamesCannotRemove() {
    for (JsonObjectBase<?> obj : List.of(gsonObj, jacksonObj, jackson3Obj, orgObj, jakartaObj)) {
      int size = obj.size();
      Iterator<String> names = obj.names();
      names.next();
      assertThrows(UnsupportedOperationException.class, names::remove);
      assertEquals(size, obj.size());
    }
  }

  @Test
  public void testContains() {
    assertFalse(gsonObj.contains("text"));
    assertFalse(jacksonObj.contains("text"));
    assertFalse(jackson3Obj.contains("text"));
    assertFalse(orgObj.contains("text"));
    assertFalse(jakartaObj.contains("text"));

    assertTrue(gsonObj.contains("str"));
    assertTrue(jacksonObj.contains("str"));
    assertTrue(jackson3Obj.contains("str"));
    assertTrue(orgObj.contains("str"));
    assertTrue(jakartaObj.contains("str"));
  }

  @Test
  public void testGet() {
    assertEquals(str, gsonObj.get("str").asString());
    assertEquals(Arrays.asList(i, l, d, bi, bd), gsonObj.get("num").asArray().toList());
    assertEquals(Arrays.asList((int) bytes[0], (int) bytes[1], (int) bytes[2]),
        gsonObj.get("bytes").asArray().toList());
    assertEquals(bool, gsonObj.get("bool").asBoolean());
    assertEquals(null, gsonObj.get("obj").asNull());
    assertEquals(null, gsonObj.get("none"));

    assertEquals(str, jacksonObj.get("str").asString());
    assertEquals(Arrays.asList(i, l, d, bi, bd), jacksonObj.get("num").asArray().toList());
    assertEquals(Base64.getEncoder().encodeToString(bytes), jacksonObj.get("bytes").asString());
    assertEquals(bool, jacksonObj.get("bool").asBoolean());
    assertEquals(null, jacksonObj.get("obj").asNull());
    assertEquals(null, jacksonObj.get("none"));

    assertEquals(str, jackson3Obj.get("str").asString());
    assertEquals(Arrays.asList(i, l, d, bi, bd), jackson3Obj.get("num").asArray().toList());
    assertEquals(Base64.getEncoder().encodeToString(bytes), jackson3Obj.get("bytes").asString());
    assertEquals(bool, jackson3Obj.get("bool").asBoolean());
    assertEquals(null, jackson3Obj.get("obj").asNull());
    assertEquals(null, jackson3Obj.get("none"));

    assertEquals(str, orgObj.get("str").asString());
    assertEquals(Arrays.asList(i, l, d, bi, bd), orgObj.get("num").asArray().toList());
    assertEquals(Arrays.asList((int) bytes[0], (int) bytes[1], (int) bytes[2]),
        orgObj.get("bytes").asArray().toList());
    assertEquals(bool, orgObj.get("bool").asBoolean());
    assertEquals(null, orgObj.get("obj").asNull());
    assertEquals(null, orgObj.get("none"));

    assertEquals(str, jakartaObj.get("str").asString());
    assertEquals(Arrays.asList(i, l, d, bi, bd), jakartaObj.get("num").asArray().toList());
    assertEquals(bool, jakartaObj.get("bool").asBoolean());
    assertEquals(null, jakartaObj.get("obj").asNull());
    assertEquals(null, jakartaObj.get("none"));
  }

  @Test
  public void testSize() {
    assertEquals(5, gsonObj.size());
    assertEquals(5, jacksonObj.size());
    assertEquals(5, jackson3Obj.size());
    assertEquals(5, orgObj.size());
    assertEquals(4, jakartaObj.size());
  }

  @Test
  public void testIsEmpty() {
    assertFalse(gsonObj.isEmpty());
    assertFalse(jacksonObj.isEmpty());
    assertFalse(jackson3Obj.isEmpty());
    assertFalse(orgObj.isEmpty());
    assertFalse(jakartaObj.isEmpty());

    gsonObj = new GsonJsonCore().parse("{}").asObject();
    jacksonObj = new JacksonJsonCore().parse("{}").asObject();
    jackson3Obj = new Jackson3JsonCore().parse("{}").asObject();
    orgObj = new OrgJsonCore().parse("{}").asObject();
    jakartaObj = new JakartaJsonCore().parse("{}").asObject();

    assertTrue(gsonObj.isEmpty());
    assertTrue(jacksonObj.isEmpty());
    assertTrue(jackson3Obj.isEmpty());
    assertTrue(orgObj.isEmpty());
    assertTrue(jakartaObj.isEmpty());
  }

  @Test
  public void testToMap() {
    Map<String, Object> map = new LinkedHashMap<>();
    List<Number> num = new ArrayList<>();
    num.addAll(Arrays.asList(i, l, d, bi, bd));
    map.put("str", str);
    map.put("num", num);
    map.put("bool", bool);
    map.put("obj", obj);

    assertEquals(map, jakartaObj.toMap());
    map.put("bytes", Arrays.asList((int) bytes[0], (int) bytes[1], (int) bytes[2]));
    assertEquals(map, gsonObj.toMap());
    map.put("bytes", Base64.getEncoder().encodeToString(bytes));
    assertEquals(map, jacksonObj.toMap());
    map.put("bytes", Base64.getEncoder().encodeToString(bytes));
    assertEquals(map, jackson3Obj.toMap());
    map.put("bytes", Arrays.asList((int) bytes[0], (int) bytes[1], (int) bytes[2]));
    assertEquals(map, orgObj.toMap());
  }

  @Test
  public void testStream() {
    assertEquals(StreamSupport.stream(gsonObj.spliterator(), false).collect(Collectors.toList()),
        gsonObj.stream().collect(Collectors.toList()));
    assertEquals(StreamSupport.stream(jacksonObj.spliterator(), false).collect(Collectors.toList()),
        jacksonObj.stream().collect(Collectors.toList()));
    assertEquals(
        StreamSupport.stream(jackson3Obj.spliterator(), false).collect(Collectors.toList()),
        jackson3Obj.stream().collect(Collectors.toList()));
    assertEquals(StreamSupport.stream(orgObj.spliterator(), false).collect(Collectors.toList()),
        orgObj.stream().collect(Collectors.toList()));
    assertEquals(StreamSupport.stream(jakartaObj.spliterator(), false).collect(Collectors.toList()),
        jakartaObj.stream().collect(Collectors.toList()));
  }

}
