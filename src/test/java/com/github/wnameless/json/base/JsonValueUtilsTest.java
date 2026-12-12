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
import java.util.ArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;

public class JsonValueUtilsTest {

  String str = "text";
  int i = 123;
  long l = 1234567890123456789L;
  double d = 45.67;
  boolean bool = true;
  byte[] bytes = null;
  Object obj = null;
  BigInteger bi = new BigInteger("1234567890123456789012345678901234567890");
  BigDecimal bd = new BigDecimal("45.678912367891236789123678912367891236789123");

  JsonPOJO jo = new JsonPOJO() {
    {
      setStr(str);
      setNum(new ArrayList<Object>() {
        private static final long serialVersionUID = 1L;
        {
          add(i);
          add(l);
          add(d);
          add(bi);
          add(bd);
          add(ImmutableMap.of("abc", 123));
        }
      });
      setBool(bool);
      setBytes(bytes);
      setObj(obj);
    }
  };

  JsonObjectBase<?> gsonObj;
  JsonObjectBase<?> jacksonObj;
  JsonObjectBase<?> jackson3Obj;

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
  }

  @SuppressWarnings("rawtypes")
  @Test
  public void testToObject() {
    assertEquals(JsonValueUtils.toObject(gsonObj), JsonValueUtils.toObject(jacksonObj));
    assertEquals(JsonValueUtils.toObject(gsonObj), JsonValueUtils.toObject(jackson3Obj));

    assertThrows(IllegalStateException.class, () -> {
      JsonValueUtils.toObject(new JsonValueBase() {

        @Override
        public String toJson() {
          return null;
        }

        @Override
        public boolean isObject() {
          return false;
        }

        @Override
        public boolean isArray() {
          return false;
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
        public JsonObjectBase asObject() {
          return null;
        }

        @Override
        public JsonArrayBase asArray() {
          return null;
        }

        @Override
        public JsonValueBase asValue() {
          return null;
        }

        @Override
        public String asString() {
          return null;
        }

        @Override
        public boolean asBoolean() {
          return false;
        }

        @Override
        public int asInt() {
          return 0;
        }

        @Override
        public long asLong() {
          return 0;
        }

        @Override
        public BigInteger asBigInteger() {
          return null;
        }

        @Override
        public double asDouble() {
          return 0;
        }

        @Override
        public BigDecimal asBigDecimal() {
          return null;
        }

      });
    });
  }

  @Test
  public void testToJavaNumber() {
    BigDecimal bd = new BigDecimal("123");
    assertEquals(123, JsonValueUtils.toJavaNumber(bd));
    bd = new BigDecimal(123L);
    assertEquals(123, JsonValueUtils.toJavaNumber(bd));
    bd = new BigDecimal(12345678901L);
    assertEquals(12345678901L, JsonValueUtils.toJavaNumber(bd));
    bd = new BigDecimal("12345678901234567890");
    assertEquals(new BigInteger("12345678901234567890"), JsonValueUtils.toJavaNumber(bd));
    bd = new BigDecimal("123.456");
    assertEquals(123.456, JsonValueUtils.toJavaNumber(bd));
    assertTrue(JsonValueUtils.toJavaNumber(bd) instanceof Double);
    bd = new BigDecimal("123.4560");
    assertEquals(4, bd.scale());
    assertNotEquals(123.456, JsonValueUtils.toJavaNumber(bd));
    assertTrue(JsonValueUtils.toJavaNumber(bd) instanceof BigDecimal);
    assertEquals(123.456, JsonValueUtils.toJavaNumber(bd).doubleValue());
  }

  @Test
  public void testToJavaNumberDoesNotExpandHugeExponents() {
    BigDecimal limit = new BigDecimal("1e1000");
    assertEquals(BigInteger.TEN.pow(1000), JsonValueUtils.toJavaNumber(limit));
    assertEquals(BigInteger.valueOf(-25).multiply(BigInteger.TEN.pow(1000)),
        JsonValueUtils.toJavaNumber(new BigDecimal("-25e1000")));
    for (String text : new String[] {"1e1001", "-25e1001", "1e1000000000", "0e1001"}) {
      BigDecimal bd = new BigDecimal(text);
      assertSame(bd, JsonValueUtils.toJavaNumber(bd), text);
    }
    // An integer written out in full is not expanded, so it stays a BigInteger however long
    BigInteger written = BigInteger.TEN.pow(200000).add(BigInteger.ONE);
    assertEquals(written, JsonValueUtils.toJavaNumber(new BigDecimal(written)));
  }

  @Test
  public void testHugeExponentsThroughCores() {
    String json = "{\"a\":1e1000000000,\"b\":1e2}";
    for (JsonCore<?> core : new JsonCore<?>[] {new OrgJsonCore(), new JakartaJsonCore(),
        new Jackson3JsonCore(tools.jackson.databind.json.JsonMapper.builder()
            .enable(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build())}) {
      JsonObjectCore<?> object = core.parse(json).asObject();
      Object a = object.toMap().get("a");
      assertEquals(0, new BigDecimal("1e1000000000").compareTo((BigDecimal) a), core.toString());
      assertEquals(BigInteger.valueOf(100), object.toMap().get("b"));
      assertTrue(JsonPrinter.minimalPrint(object).startsWith("{\"a\":1E+1000000000,"));
    }
  }

}
