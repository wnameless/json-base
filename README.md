![Maven Central Version](https://img.shields.io/maven-central/v/com.github.wnameless.json/json-base)
[![javadoc](https://javadoc.io/badge2/com.github.wnameless.json/json-base/javadoc.svg)](https://javadoc.io/doc/com.github.wnameless.json/json-base)
[![codecov](https://codecov.io/gh/wnameless/json-base/branch/master/graph/badge.svg)](https://codecov.io/gh/wnameless/json-base)

json-base
=============
Write your JSON-handling code once, against a small set of interfaces, and accept JSON from
Jackson 2, Jackson 3, Gson, org.json or Jakarta JSON-P without converting between them.

json-base wraps the JSON trees of those libraries. It does no object (de)serialization (POJO
mapping) and keeps every library's own behavior and settings.
[json-flattener](https://github.com/wnameless/json-flattener) is built on it.

## Quick Start
```java
JsonCore<?> jsonCore = new Jackson3JsonCore(); // or JacksonJsonCore, GsonJsonCore, OrgJsonCore, JakartaJsonCore
JsonValueCore<?> value = jsonCore.parse("{\"name\":\"json-base\",\"tags\":[\"java\",\"json\"],\"stars\":42}");

JsonObjectCore<?> obj = value.asObject();
obj.get("name").asString();         // "json-base"
obj.get("stars").asInt();           // 42
obj.get("tags").asArray().size();   // 2

obj.set("stars", jsonCore.parse("43"));
obj.get("tags").asArray().add(jsonCore.parse("\"jpms\""));

value.toJson();  // {"name":"json-base","tags":["java","json","jpms"],"stars":43}
obj.toMap();     // {name=json-base, tags=[java, json, jpms], stars=43}
```

A method written against the interfaces accepts data from any of the libraries:
```java
int countTags(JsonValueBase<?> json) {
  return json.asObject().get("tags").asArray().size();
}

countTags(new Jackson3JsonCore().parse(text));                       // parsed by json-base
countTags(new GsonJsonValue(JsonParser.parseString(text)));          // a Gson JsonElement you already have
countTags(new OrgJsonValue(new JSONObject(text)));                   // an org.json JSONObject
```

## Installation
```xml
<dependency>
    <groupId>com.github.wnameless.json</groupId>
    <artifactId>json-base</artifactId>
    <version>${newestVersion}</version>
    <!-- Newest version shows in the maven-central badge above -->
</dependency>
```
Java 17 or later is required. json-base is a Java module (`com.github.wnameless.json.base`).

json-base brings no JSON library with it: add the one you use to your own dependencies.

| Library     | Dependency                                     | Core               | Value wrapper       |
| ----------- | ---------------------------------------------- | ------------------ | ------------------- |
| Jackson 3   | `tools.jackson.core:jackson-databind`          | `Jackson3JsonCore` | `Jackson3JsonValue` |
| Jackson 2   | `com.fasterxml.jackson.core:jackson-databind`  | `JacksonJsonCore`  | `JacksonJsonValue`  |
| Gson        | `com.google.code.gson:gson`                    | `GsonJsonCore`     | `GsonJsonValue`     |
| org.json    | `org.json:json`                                | `OrgJsonCore`      | `OrgJsonValue`      |
| Jakarta     | `org.eclipse.parsson:jakarta.json`             | `JakartaJsonCore`  | `JakartaJsonValue`  |

## Core concepts
| Type                                                  | What it is for                                                                                   |
| ----------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| `JsonCore<?>`                                         | Parses JSON (`parse`) and writes it with the library's settings (`toJson`).                        |
| `JsonValueBase<?>`, `JsonObjectBase<?>`, `JsonArrayBase<?>` | Read-only access. The best parameter type for code that only reads JSON.                    |
| `JsonValueCore<?>`, `JsonObjectCore<?>`, `JsonArrayCore<?>` | Adds changes (`set`, `add`, `remove`) and `getSource()`, which returns the library's own node. |

A value is one of the six JSON types: check it with `isObject()`, `isArray()`, `isString()`,
`isNumber()`, `isBoolean()` or `isNull()`, then read it with `asObject()`, `asArray()`,
`asString()`, `asInt()`, `asNumber()` and so on. Objects and arrays are `Iterable`, and have
`stream()`, `size()` and `toMap()` / `toList()`.

**Wrap a node you already have** with the value wrapper of its library (table above), e.g.
`new Jackson3JsonValue(jsonNode)`, `new GsonJsonValue(jsonElement)`, `new OrgJsonValue(jsonObject)`
or `new JakartaJsonValue(jsonValue)`.

**Use the library's own features** through `getSource()`. The wrappers of each library return their
own types, so no cast is needed when the type is known:
```java
Jackson3JsonValue value = new Jackson3JsonCore().parse(text);
JsonNode node = value.getSource();
```

**Configure the library** by giving its core your own mapper or Gson:
`new Jackson3JsonCore(objectMapper)`, `new JacksonJsonCore(objectMapper)`, `new GsonJsonCore(gson)`,
`new JakartaJsonCore(jsonReaderFactory)`.

## Common tasks

### Reading numbers
`asInt()`, `asLong()`, `asDouble()`, `asBigInteger()` and `asBigDecimal()` convert as their names
say. `asNumber()` (also used by `toMap()` / `toList()`) picks the Java type from the size and scale
of the number:

| JSON                    | `asNumber()`  |
| ----------------------- | ------------- |
| `100`                   | `Integer`     |
| `12345678901`           | `Long`        |
| `123456789012345678901` | `BigInteger`  |
| `1.5`                   | `Double`      |
| `1.50`                  | `BigDecimal` (the scale is kept) |
| `1e2`                   | `BigInteger`  |
| `1e1001`                | `BigDecimal` (an exponent over 1,000 is not expanded) |

By default Jackson reads every decimal and exponent as a `double`, so `1.50` and `1e2` give
`Double` and `1e1001` gives `Infinity`. Enable `DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS`
on the mapper to get the types above.

### Changing data
Changes made through nested wrappers show in their parents, on every library:
```java
JsonValueCore<?> root = jsonCore.parse("{\"a\":{}}");
root.asObject().get("a").asObject().set("b", jsonCore.parse("1"));
root.toJson(); // {"a":{"b":1}}
```
- A value set into or added to an object or array is held by it, not copied.
- Only values of the same library can be set or added; others throw `ClassCastException`.
- An index out of range throws `IndexOutOfBoundsException`, and `set` does not extend an array.

### Writing JSON
| Method                       | Writes with                                                                                        |
| ---------------------------- | -------------------------------------------------------------------------------------------------- |
| `value.toJson()`             | The library's default writer.                                                                      |
| `jsonCore.toJson(value)`     | The core's settings: e.g. the `ObjectMapper`'s `INDENT_OUTPUT` and nesting limits, or the `Gson`'s pretty printing and HTML escaping. |
| `JsonPrinter.minimalPrint(value)` / `prettyPrint(value)` | No library at all: the value is read through the interfaces, so any `JsonValueBase` can be printed. |

```java
JsonCore<?> jsonCore = new GsonJsonCore(new GsonBuilder().setPrettyPrinting().create());
jsonCore.toJson(jsonCore.parse("{\"a\":null}"));
// {
//   "a": null
// }
```
- `GsonJsonCore` always writes nulls, even if its `Gson` does not `serializeNulls()`, so no member
  is dropped. To write exactly as your `Gson` does, null members dropped included, use
  `gson.toJson(value.getSource())`.
- `OrgJsonCore`, `JakartaJsonCore` and cores created without settings write as `value.toJson()`
  does.
- The Jackson and Gson cores throw `IllegalArgumentException` for a value of another library.

`JsonPrinter` prints strings escaped as JSON requires, and numbers as `asBigDecimal().toString()`,
so value and scale stay exact (`1e2` prints as `1E+2`). A non-finite number (e.g. `1e400` read by
default Jackson) prints as the string `"Infinity"`, `"-Infinity"` or `"NaN"`. The `String`
overloads, `JsonPrinter.minimalPrint(json)` and `prettyPrint(json)`, only change the whitespace of
a JSON text and copy strings and numbers as they are, so the two can differ:
```java
JsonValueCore<?> value = new GsonJsonCore().parse("{ \"a\" : [ 1e2 ] }");
JsonPrinter.minimalPrint(value);          // {"a":[1E+2]}
JsonPrinter.minimalPrint(value.toJson()); // {"a":[1e2]}
JsonPrinter.prettyPrint(value.toJson());  // the same layout as Jackson's default pretty printer
```

### Unmodifiable views
The Base interfaces have no methods that change data, but the values they hand out are Core
wrappers, which can be cast back. To hand data to code that must not change it, wrap it in a view:
```java
UnmodifiableJsonValue view = JsonValueUtils.unmodifiableValue(value);
view.asObject().get("tags");  // children are views too
```
- Like `Collections#unmodifiableList`, it is a view, not a copy: nothing can be changed through it,
  but changes made through the wrapped value show in it. For a value nobody can change, wrap a copy:
  `JsonValueUtils.unmodifiableValue(jsonCore.parse(value.toJson()))`.
- A view has no `getSource()` and cannot be cast back. It cannot be set into another tree either:
  parse it, `jsonCore.parse(view.toJson())`.
- A view equals the value it wraps, in both directions. `jsonCore.toJson(view)` and `JsonPrinter`
  write it like the wrapped value.
- `JsonValueUtils.isUnmodifiable(value)` tells views apart from other values, e.g. before changing a
  value of unknown origin. A value that is not a view may still be read-only: only a
  `JsonValueCore` can be changed.

## Library differences
json-base does not change what a library does: configure it through its core, or choose another
library.
- **Equality:** values are equal only within one library (and one wrapper kind: the value and
  object wrappers of one object are not equal). Each library compares its own way, e.g. org.json
  compares numbers by value, so `1` equals `1.0` there, while Jackson does not.
- **Jackson:** decimals are `double` by default (see [Reading numbers](#reading-numbers)), and
  `toJson()` writes a non-finite number as the string `"Infinity"` / `"NaN"`.
- **org.json:** object members are not kept in order, and a negative zero is read as `-0.0`.
- **Jakarta:** Jakarta values are immutable, so its wrappers share changeable nodes instead:
  - `getSource()` returns the wrapped Jakarta value until something in it is changed, and a value
    rebuilt from the changed data after that.
  - A change rebuilds the changed container and every one above it with the default configuration,
    so reader settings such as `JsonGenerator.PRETTY_PRINTING` are lost for them.
  - Only wrappers handed out by one another share nodes: two wrappers created separately around the
    same Jakarta value do not see each other's changes.
  - Several threads may read one tree at once, as long as none of them changes it.
- **Input that is not JSON** (an empty string, content after the value, lenient syntax) is up to the
  library: it may throw or accept it.
- **Threads:** as with the libraries themselves, several threads may read one tree at once, as long
  as none of them changes it, on every library (for Jakarta, json-base makes sure of it, see above).
  Reading while another thread changes the tree is not supported.

## Implementing the interfaces
To support another JSON library, or data with no library behind it, implement `JsonValueBase`,
`JsonObjectBase` and `JsonArrayBase` for read-only access, and also `JsonCore`, `JsonValueCore`,
`JsonObjectCore` and `JsonArrayCore` for changes. The implementations in this library keep these
rules, and code written against the interfaces may rely on them:
- `get`, `set` and `remove` of an array throw `IndexOutOfBoundsException` for an index out of
  range; `set` does not extend the array.
- `set` and `add` throw `ClassCastException` for a value whose source is not of the same library.
- Changes made through the values `asObject()`, `asArray()`, `get` and iteration hand out show in
  their parents.
- `equals` is symmetric with unmodifiable views when it lets a view decide, which needs no access
  to the value the view wraps:
  ```java
  public boolean equals(Object o) {
    if (JsonValueUtils.isUnmodifiable(o)) return o.equals(this);
    ...
  }
  ```

An implementation with no JSON library behind it can implement `toJson()` as
`return JsonPrinter.minimalPrint(this);`. One that wraps a JSON library should write with that
library instead.

See the [javadoc](https://javadoc.io/doc/com.github.wnameless.json/json-base) for every method.
