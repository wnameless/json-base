/*
 *
 * Copyright 2019 Wei-Ming Wu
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

import static org.junit.Assert.assertSame;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.testing.EqualsTester;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import jakarta.json.Json;
import jakarta.json.JsonValue;

public class JsonValueBaseTest {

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

  JsonValueBase<?> jsonValue;

  @Test
  public void testConstructorException() {
    assertThrows(NullPointerException.class, () -> {
      new GsonJsonValue(null);
    });
    assertThrows(NullPointerException.class, () -> {
      new JacksonJsonValue(null);
    });
    assertThrows(NullPointerException.class, () -> {
      new Jackson3JsonValue(null);
    });
    assertThrows(NullPointerException.class, () -> {
      new OrgJsonValue((Object) null);
    });
    assertThrows(NullPointerException.class, () -> {
      new OrgJsonValue((JSONTokener) null);
    });
    assertThrows(IllegalArgumentException.class, () -> {
      new OrgJsonValue(new ArrayList<String>());
    });
    assertThrows(NullPointerException.class, () -> {
      new JakartaJsonValue(null);
    });
  }

  @Test
  public void testGsonValue() {
    Gson gson = new GsonBuilder().serializeNulls().create();
    str = "\"text\\";
    jo.setStr(str);
    JsonElement jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    jsonValue = new GsonJsonValue(jsonElement);

    assertTrue(jsonValue.isObject());
    assertFalse(jsonValue.asObject().get("str").isObject());
    assertTrue(jsonValue.asObject().get("str").isString());
    assertFalse(jsonValue.asObject().get("num").isString());
    assertEquals(str, jsonValue.asObject().get("str").asString());
    assertTrue(jsonValue.asObject().get("num").isArray());
    assertFalse(jsonValue.isArray());
    assertTrue(jsonValue.asObject().get("num").asArray().get(0).isNumber());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asInt());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(1).isNumber());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asLong());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(2).isNumber());
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asDouble(), 0.0);
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asNumber());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asBigInteger());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asNumber());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asBigDecimal());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").isArray());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(0).isNumber());
    assertEquals((int) bytes[0], jsonValue.asObject().get("bytes").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(1).isNumber());
    assertEquals((int) bytes[1], jsonValue.asObject().get("bytes").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(2).isNumber());
    assertEquals((int) bytes[2], jsonValue.asObject().get("bytes").asArray().get(2).asNumber());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertSame(null, jsonValue.asObject().get("obj").asNull());

    assertSame(jsonValue, jsonValue.asValue());

    new EqualsTester().addEqualityGroup(jsonValue).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject()).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject().get("num").asArray()).testEquals();

    assertEquals("\"\\\"text\\\\\"", jsonValue.asObject().get("str").toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").toJson());
    assertEquals("true", jsonValue.asObject().get("bool").toJson());
    assertEquals("null", jsonValue.asObject().get("obj").toJson());

    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertTrue(jsonValue.asObject().get("bool").asBoolean());
    jo.setBool(false);
    jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    jsonValue = new GsonJsonValue(jsonElement);
    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertFalse(jsonValue.asObject().get("bool").asBoolean());
  }

  @Test
  public void testGsonValueToJson() {
    Gson gson = new GsonBuilder().serializeNulls().create();
    JsonElement jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    GsonJsonValue jsonValue = new GsonJsonValue(jsonElement);
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":[49,50,51],\"obj\":null}",
        jsonValue.toJson());
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":[49,50,51],\"obj\":null}",
        jsonValue.asObject().toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").asArray().toJson());
  }

  @Test
  public void testJacksonValue() {
    str = "\"text\\";
    jo.setStr(str);
    JsonNode jsonNode = new ObjectMapper().valueToTree(jo);
    jsonValue = new JacksonJsonValue(jsonNode);

    assertTrue(jsonValue.isObject());
    assertFalse(jsonValue.asObject().get("str").isObject());
    assertTrue(jsonValue.asObject().get("str").isString());
    assertFalse(jsonValue.asObject().get("num").isString());
    assertEquals(str, jsonValue.asObject().get("str").asString());
    assertTrue(jsonValue.asObject().get("num").isArray());
    assertFalse(jsonValue.isArray());
    assertTrue(jsonValue.asObject().get("num").asArray().get(0).isNumber());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asInt());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(1).isNumber());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asLong());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(2).isNumber());
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asDouble(), 0.0);
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asNumber());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asBigInteger());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asNumber());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asBigDecimal());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").isString());
    assertEquals(Base64.getEncoder().encodeToString(bytes),
        jsonValue.asObject().get("bytes").asString());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertSame(null, jsonValue.asObject().get("obj").asNull());

    assertSame(jsonValue, jsonValue.asValue());

    new EqualsTester().addEqualityGroup(jsonValue).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject()).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject().get("num").asArray()).testEquals();

    assertEquals("\"\\\"text\\\\\"", jsonValue.asObject().get("str").toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").toJson());
    assertEquals("true", jsonValue.asObject().get("bool").toJson());
    assertEquals("null", jsonValue.asObject().get("obj").toJson());

    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertTrue(jsonValue.asObject().get("bool").asBoolean());
    jo.setBool(false);
    jsonNode = new ObjectMapper().valueToTree(jo);
    jsonValue = new JacksonJsonValue(jsonNode);
    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertFalse(jsonValue.asObject().get("bool").asBoolean());
  }

  @Test
  public void testJacksonValueToJson() {
    JsonNode jsonNode = new ObjectMapper().valueToTree(jo);
    JacksonJsonValue jsonValue = new JacksonJsonValue(jsonNode);
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":\"MTIz\",\"obj\":null}",
        jsonValue.toJson());
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":\"MTIz\",\"obj\":null}",
        jsonValue.asObject().toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").asArray().toJson());
  }

  @Test
  public void testJackson3Value() {
    str = "\"text\\";
    jo.setStr(str);
    tools.jackson.databind.JsonNode jsonNode =
        new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    jsonValue = new Jackson3JsonValue(jsonNode);

    assertTrue(jsonValue.isObject());
    assertFalse(jsonValue.asObject().get("str").isObject());
    assertTrue(jsonValue.asObject().get("str").isString());
    assertFalse(jsonValue.asObject().get("num").isString());
    assertEquals(str, jsonValue.asObject().get("str").asString());
    assertTrue(jsonValue.asObject().get("num").isArray());
    assertFalse(jsonValue.isArray());
    assertTrue(jsonValue.asObject().get("num").asArray().get(0).isNumber());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asInt());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(1).isNumber());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asLong());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(2).isNumber());
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asDouble(), 0.0);
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asNumber());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asBigInteger());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asNumber());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asBigDecimal());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").isString());
    assertEquals(Base64.getEncoder().encodeToString(bytes),
        jsonValue.asObject().get("bytes").asString());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertSame(null, jsonValue.asObject().get("obj").asNull());

    assertSame(jsonValue, jsonValue.asValue());

    new EqualsTester().addEqualityGroup(jsonValue).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject()).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject().get("num").asArray()).testEquals();

    assertEquals("\"\\\"text\\\\\"", jsonValue.asObject().get("str").toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").toJson());
    assertEquals("true", jsonValue.asObject().get("bool").toJson());
    assertEquals("null", jsonValue.asObject().get("obj").toJson());

    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertTrue(jsonValue.asObject().get("bool").asBoolean());
    jo.setBool(false);
    jsonNode = new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    jsonValue = new Jackson3JsonValue(jsonNode);
    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertFalse(jsonValue.asObject().get("bool").asBoolean());
  }

  @Test
  public void testJackson3BinaryNode() {
    // Which node valueToTree(byte[]) builds depends on the Jackson 3 version (a POJONode up to
    // 3.0.x, a BinaryNode in 3.3.0), so both are built directly
    byte[] data = "123".getBytes(StandardCharsets.UTF_8);
    tools.jackson.databind.node.JsonNodeFactory factory =
        tools.jackson.databind.node.JsonNodeFactory.instance;
    for (tools.jackson.databind.JsonNode node : new tools.jackson.databind.JsonNode[] {
        factory.binaryNode(data), factory.pojoNode(data)}) {
      Jackson3JsonValue value = new Jackson3JsonValue(node);
      assertTrue(value.isString());
      assertEquals(Base64.getEncoder().encodeToString(data), value.asString());
    }
  }

  @Test
  public void testJackson3ValueToJson() {
    tools.jackson.databind.JsonNode jsonNode =
        new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    Jackson3JsonValue jsonValue = new Jackson3JsonValue(jsonNode);
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":\"MTIz\",\"obj\":null}",
        jsonValue.toJson());
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":\"MTIz\",\"obj\":null}",
        jsonValue.asObject().toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").asArray().toJson());
  }

  @Test
  public void testOrgValue() {
    str = "\"text\\";
    jo.setStr(str);
    jo.setObj(JSONObject.NULL);
    jsonValue = new OrgJsonValue(new JSONObject(jo));

    assertTrue(jsonValue.isObject());
    assertFalse(jsonValue.asObject().get("str").isObject());
    assertTrue(jsonValue.asObject().get("str").isString());
    assertFalse(jsonValue.asObject().get("num").isString());
    assertEquals(str, jsonValue.asObject().get("str").asString());
    assertTrue(jsonValue.asObject().get("num").isArray());
    assertFalse(jsonValue.isArray());
    assertTrue(jsonValue.asObject().get("num").asArray().get(0).isNumber());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asInt());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(1).isNumber());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asLong());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(2).isNumber());
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asDouble(), 0.0);
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asNumber());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asBigInteger());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asNumber());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asBigDecimal());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").isArray());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(0).isNumber());
    assertEquals((int) bytes[0], jsonValue.asObject().get("bytes").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(1).isNumber());
    assertEquals((int) bytes[1], jsonValue.asObject().get("bytes").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("bytes").asArray().get(2).isNumber());
    assertEquals((int) bytes[2], jsonValue.asObject().get("bytes").asArray().get(2).asNumber());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertSame(null, jsonValue.asObject().get("obj").asNull());

    assertSame(jsonValue, jsonValue.asValue());

    new EqualsTester().addEqualityGroup(jsonValue).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject()).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject().get("num").asArray()).testEquals();
    assertTrue(jsonValue.equals(new OrgJsonValue(new JSONObject(jo))));
    assertFalse(jsonValue.equals(jsonValue.asObject().get("str")));
    assertTrue(jsonValue.asObject().get("num").equals(jsonValue.asObject().get("num")));
    assertFalse(jsonValue.asObject().get("num").equals(jsonValue));

    assertEquals("\"\\\"text\\\\\"", jsonValue.asObject().get("str").toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").toJson());
    assertEquals("true", jsonValue.asObject().get("bool").toJson());
    assertEquals("null", jsonValue.asObject().get("obj").toJson());

    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertTrue(jsonValue.asObject().get("bool").asBoolean());
    jo.setBool(false);
    jsonValue = new OrgJsonValue(new JSONObject(jo));
    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertFalse(jsonValue.asObject().get("bool").asBoolean());
  }

  @Test
  public void testOrgValueToJson() {
    jo.setObj(JSONObject.NULL);
    jsonValue = new OrgJsonValue(new JSONObject(jo));
    assertEquals(new OrgJsonCore().parse(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":[49,50,51],\"obj\":null}"),
        new OrgJsonCore().parse(jsonValue.toJson()));
    assertEquals(new OrgJsonCore().parse(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"bytes\":[49,50,51],\"obj\":null}"),
        new OrgJsonCore().parse(jsonValue.asObject().toJson()));
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").asArray().toJson());
  }

  @Test
  public void testJakartaValue() {
    str = "\"text\\";
    jsonValue = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", bool).add("obj", JsonValue.NULL).build());

    assertTrue(jsonValue.isObject());
    assertFalse(jsonValue.asObject().get("str").isObject());
    assertTrue(jsonValue.asObject().get("str").isString());
    assertFalse(jsonValue.asObject().get("num").isString());
    assertEquals(str, jsonValue.asObject().get("str").asString());
    assertTrue(jsonValue.asObject().get("num").isArray());
    assertFalse(jsonValue.isArray());
    assertTrue(jsonValue.asObject().get("num").asArray().get(0).isNumber());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asInt());
    assertEquals(i, jsonValue.asObject().get("num").asArray().get(0).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(1).isNumber());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asLong());
    assertEquals(l, jsonValue.asObject().get("num").asArray().get(1).asNumber());
    assertTrue(jsonValue.asObject().get("num").asArray().get(2).isNumber());
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asDouble(), 0.0);
    assertEquals(d, jsonValue.asObject().get("num").asArray().get(2).asNumber());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asBigInteger());
    assertEquals(bi, jsonValue.asObject().get("num").asArray().get(3).asNumber());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asBigDecimal());
    assertEquals(bd, jsonValue.asObject().get("num").asArray().get(4).asNumber());
    assertTrue(jsonValue.asObject().get("obj").isNull());
    assertSame(null, jsonValue.asObject().get("obj").asNull());

    assertSame(jsonValue, jsonValue.asValue());

    new EqualsTester().addEqualityGroup(jsonValue).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject()).testEquals();
    new EqualsTester().addEqualityGroup(jsonValue.asObject().get("num").asArray()).testEquals();

    assertEquals("\"\\\"text\\\\\"", jsonValue.asObject().get("str").toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").toJson());
    assertEquals("true", jsonValue.asObject().get("bool").toJson());
    assertEquals("null", jsonValue.asObject().get("obj").toJson());

    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertTrue(jsonValue.asObject().get("bool").asBoolean());
    assertThrows(UnsupportedOperationException.class, () -> {
      jsonValue.asObject().get("num").asBoolean();
    });
    jsonValue = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", false).add("obj", JsonValue.NULL).build());
    assertTrue(jsonValue.asObject().get("bool").isBoolean());
    assertFalse(jsonValue.asObject().get("bool").asBoolean());
  }

  @Test
  public void testJakartaValueToJson() {
    jsonValue = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", bool).add("obj", JsonValue.NULL).build());
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"obj\":null}",
        jsonValue.toJson());
    assertEquals(
        "{\"str\":\"text\",\"num\":[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123],\"bool\":true,\"obj\":null}",
        jsonValue.asObject().toJson());
    assertEquals(
        "[123,1234567890123456789,45.67,1234567890123456789012345678901234567890,45.678912367891236789123678912367891236789123]",
        jsonValue.asObject().get("num").asArray().toJson());
  }

  @Test
  public void testGsonArrayIterable() {
    Gson gson = new GsonBuilder().serializeNulls().create();
    JsonElement jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    GsonJsonValue gsonJson = new GsonJsonValue(jsonElement);

    JsonArrayBase<GsonJsonValue> array = gsonJson.asObject().get("num").asArray();
    Iterator<GsonJsonValue> iter = array.iterator();

    assertEquals(array.get(0), iter.next());
    assertEquals(array.get(1), iter.next());
    assertEquals(array.get(2), iter.next());
    assertEquals(array.get(3), iter.next());
    assertEquals(array.get(4), iter.next());
    assertFalse(iter.hasNext());

    assertFalse(array.isEmpty());
    jsonElement = gson.toJsonTree(new ArrayList<>(), new TypeToken<ArrayList<?>>() {}.getType());
    gsonJson = new GsonJsonValue(jsonElement);
    array = gsonJson.asArray();
    assertTrue(array.isEmpty());
  }

  @Test
  public void testGsonObjectIterable() {
    Gson gson = new GsonBuilder().serializeNulls().create();
    JsonElement jsonElement = gson.toJsonTree(jo, new TypeToken<JsonPOJO>() {}.getType());
    GsonJsonValue jsonValue = new GsonJsonValue(jsonElement);
    GsonJsonObject gsonObject = jsonValue.asObject();

    Iterator<Entry<String, GsonJsonValue>> iter = gsonObject.iterator();

    Entry<String, GsonJsonValue> element = iter.next();
    assertEquals("str", element.getKey());
    assertEquals(gsonObject.get("str"), element.getValue());

    element = iter.next();
    assertEquals("num", element.getKey());
    assertEquals(gsonObject.get("num"), element.getValue());

    element = iter.next();
    assertEquals("bool", element.getKey());
    assertEquals(gsonObject.get("bool"), element.getValue());

    element = iter.next();
    assertEquals("bytes", element.getKey());
    assertEquals(gsonObject.get("bytes"), element.getValue());

    element = iter.next();
    assertEquals("obj", element.getKey());
    assertEquals(gsonObject.get("obj"), element.getValue());

    assertFalse(iter.hasNext());

    assertFalse(gsonObject.isEmpty());
    jsonElement = gson.toJsonTree(new Object(), new TypeToken<Object>() {}.getType());
    jsonValue = new GsonJsonValue(jsonElement);
    gsonObject = jsonValue.asObject();
    assertTrue(gsonObject.isEmpty());
  }

  @Test
  public void testJacksonArrayIterable() {
    JsonNode jsonNode = new ObjectMapper().valueToTree(jo);
    JacksonJsonValue jacksonJson = new JacksonJsonValue(jsonNode);

    JsonArrayBase<JacksonJsonValue> array = jacksonJson.asObject().get("num").asArray();
    Iterator<JacksonJsonValue> iter = array.iterator();

    assertEquals(array.get(0), iter.next());
    assertEquals(array.get(1), iter.next());
    assertEquals(array.get(2), iter.next());
    assertEquals(array.get(3), iter.next());
    assertEquals(array.get(4), iter.next());
    assertFalse(iter.hasNext());

    assertFalse(array.isEmpty());
    jsonNode = new ObjectMapper().valueToTree(new ArrayList<>());
    jacksonJson = new JacksonJsonValue(jsonNode);
    array = jacksonJson.asArray();
    assertTrue(array.isEmpty());
  }

  @Test
  public void testJacksonObjectIterable() {
    JsonNode jsonNode = new ObjectMapper().valueToTree(jo);
    JacksonJsonValue jacksonJson = new JacksonJsonValue(jsonNode);
    JacksonJsonObject jacksonObject = jacksonJson.asObject();

    Iterator<Entry<String, JacksonJsonValue>> iter = jacksonObject.iterator();

    Entry<String, JacksonJsonValue> element = iter.next();
    assertEquals("str", element.getKey());
    assertEquals(jacksonObject.get("str"), element.getValue());

    element = iter.next();
    assertEquals("num", element.getKey());
    assertEquals(jacksonObject.get("num"), element.getValue());

    element = iter.next();
    assertEquals("bool", element.getKey());
    assertEquals(jacksonObject.get("bool"), element.getValue());

    element = iter.next();
    assertEquals("bytes", element.getKey());
    assertEquals(jacksonObject.get("bytes"), element.getValue());

    element = iter.next();
    assertEquals("obj", element.getKey());
    assertEquals(jacksonObject.get("obj"), element.getValue());

    assertFalse(iter.hasNext());

    assertFalse(jacksonObject.isEmpty());
    jsonNode = new ObjectMapper().valueToTree(new HashMap<>());
    jacksonJson = new JacksonJsonValue(jsonNode);
    jacksonObject = jacksonJson.asObject();
    assertTrue(jacksonObject.isEmpty());
  }

  @Test
  public void testJackson3ArrayIterable() {
    tools.jackson.databind.JsonNode jsonNode =
        new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    Jackson3JsonValue jacksonJson = new Jackson3JsonValue(jsonNode);

    JsonArrayBase<Jackson3JsonValue> array = jacksonJson.asObject().get("num").asArray();
    Iterator<Jackson3JsonValue> iter = array.iterator();

    assertEquals(array.get(0), iter.next());
    assertEquals(array.get(1), iter.next());
    assertEquals(array.get(2), iter.next());
    assertEquals(array.get(3), iter.next());
    assertEquals(array.get(4), iter.next());
    assertFalse(iter.hasNext());

    assertFalse(array.isEmpty());
    jsonNode = new tools.jackson.databind.ObjectMapper().valueToTree(new ArrayList<>());
    jacksonJson = new Jackson3JsonValue(jsonNode);
    array = jacksonJson.asArray();
    assertTrue(array.isEmpty());
  }

  @Test
  public void testJackson3ObjectIterable() {
    tools.jackson.databind.JsonNode jsonNode =
        new tools.jackson.databind.ObjectMapper().valueToTree(jo);
    Jackson3JsonValue jacksonJson = new Jackson3JsonValue(jsonNode);
    Jackson3JsonObject jacksonObject = jacksonJson.asObject();

    Iterator<Entry<String, Jackson3JsonValue>> iter = jacksonObject.iterator();

    Entry<String, Jackson3JsonValue> element = iter.next();
    assertEquals("str", element.getKey());
    assertEquals(jacksonObject.get("str"), element.getValue());

    element = iter.next();
    assertEquals("num", element.getKey());
    assertEquals(jacksonObject.get("num"), element.getValue());

    element = iter.next();
    assertEquals("bool", element.getKey());
    assertEquals(jacksonObject.get("bool"), element.getValue());

    element = iter.next();
    assertEquals("bytes", element.getKey());
    assertEquals(jacksonObject.get("bytes"), element.getValue());

    element = iter.next();
    assertEquals("obj", element.getKey());
    assertEquals(jacksonObject.get("obj"), element.getValue());

    assertFalse(iter.hasNext());

    assertFalse(jacksonObject.isEmpty());
    jsonNode = new tools.jackson.databind.ObjectMapper().valueToTree(new HashMap<>());
    jacksonJson = new Jackson3JsonValue(jsonNode);
    jacksonObject = jacksonJson.asObject();
    assertTrue(jacksonObject.isEmpty());
  }

  @Test
  public void testOrgArrayIterable() {
    OrgJsonValue orgJson = new OrgJsonValue(new JSONObject(jo));

    JsonArrayBase<OrgJsonValue> array = orgJson.asObject().get("num").asArray();
    Iterator<OrgJsonValue> iter = array.iterator();

    assertEquals(array.get(0), iter.next());
    assertEquals(array.get(1), iter.next());
    assertEquals(array.get(2), iter.next());
    assertEquals(array.get(3), iter.next());
    assertEquals(array.get(4), iter.next());
    assertFalse(iter.hasNext());

    assertFalse(array.isEmpty());
    orgJson = new OrgJsonValue(new JSONArray(new ArrayList<>()));
    array = orgJson.asArray();
    assertTrue(array.isEmpty());
  }

  @Test
  public void testOrgObjectIterable() {
    jo.setObj(JSONObject.NULL);
    OrgJsonObject orgObject = new OrgJsonValue(new JSONObject(jo)).asObject();

    Iterator<Entry<String, OrgJsonValue>> iter = orgObject.iterator();

    Entry<String, OrgJsonValue> element = iter.next();
    List<String> keys = new ArrayList<>(Arrays.asList("str", "num", "bool", "obj"));
    // assertEquals("str", element.getKey());
    assertEquals(orgObject.get(element.getKey()), element.getValue());
    keys.remove(element.getKey());

    element = iter.next();
    // assertEquals("num", element.getKey());
    assertEquals(orgObject.get(element.getKey()), element.getValue());
    keys.remove(element.getKey());

    element = iter.next();
    // assertEquals("bool", element.getKey());
    assertEquals(orgObject.get(element.getKey()), element.getValue());
    keys.remove(element.getKey());

    element = iter.next();
    // assertEquals("bytes", element.getKey());
    assertEquals(orgObject.get(element.getKey()), element.getValue());
    keys.remove(element.getKey());

    element = iter.next();
    // assertEquals("obj", element.getKey());
    assertEquals(orgObject.get(element.getKey()), element.getValue());
    keys.remove(element.getKey());

    assertTrue(keys.isEmpty());
    assertFalse(iter.hasNext());

    assertFalse(orgObject.isEmpty());
    orgObject = new OrgJsonValue(new JSONObject(new HashMap<>())).asObject();
    assertTrue(orgObject.isEmpty());
  }

  @Test
  public void testJakartaArrayIterable() {
    JakartaJsonValue jakartaJson = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", bool).add("obj", JsonValue.NULL).build());

    JsonArrayBase<JakartaJsonValue> array = jakartaJson.asObject().get("num").asArray();
    Iterator<JakartaJsonValue> iter = array.iterator();

    assertEquals(array.get(0), iter.next());
    assertEquals(array.get(1), iter.next());
    assertEquals(array.get(2), iter.next());
    assertEquals(array.get(3), iter.next());
    assertEquals(array.get(4), iter.next());
    assertFalse(iter.hasNext());

    assertFalse(array.isEmpty());
    jakartaJson = new JakartaJsonValue(Json.createArrayBuilder().build());
    array = jakartaJson.asArray();
    assertTrue(array.isEmpty());
  }

  @Test
  public void testJakartaObjectIterable() {
    JakartaJsonValue jakartaJson = new JakartaJsonValue(Json.createObjectBuilder().add("str", str)
        .add("num", Json.createArrayBuilder().add(i).add(l).add(d).add(bi).add(bd).build())
        .add("bool", bool).add("obj", JsonValue.NULL).build());
    JakartaJsonObject jakartaObject = jakartaJson.asObject();

    Iterator<Entry<String, JakartaJsonValue>> iter = jakartaObject.iterator();

    Entry<String, JakartaJsonValue> element = iter.next();
    assertEquals("str", element.getKey());
    assertEquals(jakartaObject.get("str"), element.getValue());

    element = iter.next();
    assertEquals("num", element.getKey());
    assertEquals(jakartaObject.get("num"), element.getValue());

    element = iter.next();
    assertEquals("bool", element.getKey());
    assertEquals(jakartaObject.get("bool"), element.getValue());

    element = iter.next();
    assertEquals("obj", element.getKey());
    assertEquals(jakartaObject.get("obj"), element.getValue());

    assertFalse(iter.hasNext());

    assertFalse(jakartaObject.isEmpty());
    jakartaJson = new JakartaJsonValue(Json.createObjectBuilder().build());
    jakartaObject = jakartaJson.asObject();
    assertTrue(jakartaObject.isEmpty());
  }

}
