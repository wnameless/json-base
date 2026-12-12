![Maven Central Version](https://img.shields.io/maven-central/v/com.github.wnameless.json/json-base)
[![codecov](https://codecov.io/gh/wnameless/json-base/branch/master/graph/badge.svg)](https://codecov.io/gh/wnameless/json-base)

json-base
=============
A set of Java interfaces, which defines the common JSON data behaviors, can be used to decouple programming logic from JSON implementations such as Jackson, Gson, org.json and Jakarta... 

## Purpose
To avoid JSON conversion between different JSON libraries(Jackson, Gson, org.json, Jakarta...) in any JSON consuming Java method by creating generic JSON data interfaces which cover the common JSON data behaviors.

## Feature List
| Feature                                                                                                   | Description                                                                                                 |
| --------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| JSON-in JSON-out                                                                                          | Any JSON processing can always be started by JsonCore#parse and ended by Jsonable#toJson.                         |
| Any JSON implementation is completely decoupled                                                           | The JSON implementation can be switched by implementing corresponding interfaces.                                 |
| Popular JSON  implementations are supported by default                                                    | Jackson 2 and 3, Gson, org.json, Jakarta.                                                                         |
| Not involved in any Object serialization or deserialization                                               | The json-base lib just focuses on JSON data itself and nothing more.                                              |
| All special features of the selected JSON implementation are kept                                         | For example, the Gson object, which is used to create GsonJsonCore, can be configurated in advanced.            |
| All special manipulations, which require original Java types in selected JSON implementation, are capable | For example, the JsonNode object of Jackson library can always be retrieved by calling JsonSource#getSource.  |
| Java 9 modularity                                                                                         | This lib supports Java 9 modularity, but keeps Java 8 as the minimum version. Since v3.0.0, Java 17 is required. |
| Unmodifiable views                                                                                        | JsonValueUtils#unmodifiableValue / #unmodifiableObject / #unmodifiableArray wrap any value in a read-only view, like Collections#unmodifiableList. |
| Fully tested                                                                                              | The code coverage of json-base is 100%.                                                                           |

## Maven Repo
```xml
<dependency>
    <groupId>com.github.wnameless.json</groupId>
    <artifactId>json-base</artifactId>
    <version>${newestVersion}</version>
     <!-- Newest version shows in the maven-central badge above -->
</dependency>
```

## Quick Start
User can now program zir library logic based on the JSON data wrapper interfaces.
```java
public void acceptJsonVal(JsonValueBase<?> val) {
  ...
}

// At the same time, user can consume popular JSON implementations easily in zir library
public void acceptJacksonVal(JsonNode jsonNode) {
  JsonValueCore<JacksonJsonValue> val = new JacksonJsonValue(jsonNode);
  // If you are using Jackson 3:
  // JsonValueCore<Jackson3JsonValue> val = new Jackson3JsonValue(jsonNode);
  acceptJsonVal(val);
  ...
}

public void acceptGsonVal(JsonElement jsonElement) {
  JsonValueCore<GsonJsonValue> val = new GsonJsonValue(jsonElement);
  acceptJsonVal(val);
  ...
}

public void acceptOrgVal(JSONTokener jsonTokener) {
  JsonValueCore<OrgJsonValue> val = new OrgJsonValue(jsonTokener);
  acceptJsonVal(val);
  ...
}

public void acceptJakartaVal(JsonValue jsonValue) {
  JsonValueCore<JakartaJsonValue> val = new JakartaJsonValue(jsonValue);
  acceptJsonVal(val);
  ...
}
```

Sometimes, you may need a JSON parser in your library. Here is the wrapper:
```java
// GsonJsonCore, OrgJsonCore and JakartaJsonCore are also available
JsonCore<?> jsonCore = new JacksonJsonCore(); // new Jackson3JsonCore() if you are using Jackson 3
JsonValueCore<?> val = jsonCore.parse("{\"abc\":123}");
```

`Jsonable#toJson` always writes with the default settings of the JSON implementation. To write with the settings of a JsonCore, such as a customized ObjectMapper or Gson, use `JsonCore#toJson` (since v3.1.0):
```java
// Raise the nesting depth limit of Jackson 3 (500 by default) for writing
ObjectMapper mapper = JsonMapper.builder(JsonFactory.builder()
    .streamWriteConstraints(StreamWriteConstraints.builder().maxNestingDepth(2000).build())
    .build()).build();
JsonCore<?> jsonCore = new Jackson3JsonCore(mapper);
JsonValueCore<?> val = jsonCore.parse(json);
String output = jsonCore.toJson(val); // written by the mapper, not by val.toJson()
```
- JacksonJsonCore and Jackson3JsonCore write with their ObjectMapper.
- GsonJsonCore writes with its Gson, but always writes nulls, even if the Gson does not `serializeNulls()`.
- OrgJsonCore has no settings and returns `val.toJson()`.
- JakartaJsonCore returns `val.toJson()`. Values parsed by it keep the configuration of its JsonReaderFactory (e.g. `JsonGenerator.PRETTY_PRINTING`) until something in them is changed by `set`, `add` or `remove`; the changed object or array and every one above it are then rebuilt with the default configuration.
- The JsonCores created without settings (e.g. `new Jackson3JsonCore()`) also return `val.toJson()`.
- A JsonCore of Jackson or Gson throws IllegalArgumentException for a value of another JSON implementation.

Demo of some operations:
```java
JsonObjectCore<?> obj = val.asObject();
obj.set("def", jsonCore.parse("[4.56,true]"));

if (obj.get("abc").isNumber()) {
  System.out.println(obj.get("abc").asInt());
  // 123
  
  // User can chose what kind of Java Number zir want to use
  System.out.println(obj.get("abc").asBigInteger());
  // 123
  
  // The #asNumber method creates a proper Java Number by the size and scale of numeric
  System.out.println(obj.get("abc").asNumber() instanceof Integer);
  // true
}

if (obj.get("def").isArray()) {
  JsonArrayCore<?> ary = obj.get("def").asArray();
  System.out.println(ary.get(0).asDouble());
  // 4.56
  
  System.out.println(ary.get(0).asNumber() instanceof Double);
  // true
  
  // Any JsonArrayBase can be converted into a List
  System.out.println(ary.toList());
  // [4.56, true]
}

// Any JsonObjectBase can be converted into a Map
System.out.println(obj.toMap());
// {abc=123, def=[4.56, true]}

// All JSON data wrapper can be converted into a JSON string
System.out.println(obj.toJson());
// {"abc":123,"def":[4.56,true]}

// JsonPrinter can either minimal or pretty print any JSON string
System.out.println(JsonPrinter.prettyPrint(obj.toJson()));
// {
//   "abc" : 123,
//   "def" : [ 4.56, true ]
// }

// Since 3.2.0, it also prints any JsonValueBase from the tree itself, with no JSON library:
// the same output on every implementation, including your own JsonValueBase implementations
System.out.println(JsonPrinter.minimalPrint(obj));
// {"abc":123,"def":[4.56,true]}
```
`JsonPrinter#minimalPrint(JsonValueBase)` and `#prettyPrint(JsonValueBase)` read a value only through the JsonValueBase interfaces. Strings are escaped as JSON requires, numbers are printed as `asBigDecimal().toString()` so the value and scale stay exact (`1e2` is printed as `1E+2`), and a non-finite number (e.g. `1e400` read by Jackson by default) is printed as the string `"Infinity"`, `"-Infinity"` or `"NaN"`, as Jackson and json-flattener write it. Write settings of a JSON library (e.g. Gson HTML escaping) do not apply: use `JsonCore#toJson` for those. Unlike `JsonPrinter#minimalPrint(String)` / `#prettyPrint(String)`, which only change whitespace and copy strings and numbers as they are, these write them by the rules above, so `JsonPrinter.minimalPrint(value)` and `JsonPrinter.minimalPrint(value.toJson())` can differ (e.g. `1E+2` and `1e2`).

## Important
Although this library provides wrappers for Jackson 2 and 3, Gson, org.json and Jakarta, you still need to include the JSON implementation library which you are using in your dependencies.

## JSON data common interfaces
If user wants to implement zir own JSON data wrappers, here are some interfaces to work with.

For read-only access to JSON data: JsonValueBase, JsonArrayBase, JsonObjectBase <br>
For mutable JSON data: JsonCore, JsonValueCore, JsonArrayCore, JsonObjectCore

An implementation with no JSON library behind it can implement `toJson()` as `return JsonPrinter.minimalPrint(this);` (since 3.2.0). An implementation that wraps a JSON library should write with that library instead.

Changes made through nested wrappers show in their parents on every implementation. The wrappers handed out by `asObject()`, `asArray()`, `asValue()`, `get` and iteration share the data they wrap, and a value set into or added to an object or array is held by it, not copied:
```java
JsonValueCore<?> root = jsonCore.parse("{\"a\":{}}");
root.asObject().get("a").asObject().set("b", jsonCore.parse("1"));
root.toJson(); // {"a":{"b":1}}
```
Jakarta values are immutable, so the Jakarta wrappers share changeable nodes instead. As a result:
- `getSource()` returns the wrapped Jakarta value until something in it is changed, and a Jakarta value built from the changed data after that.
- Only wrappers handed out by one another share nodes: two wrappers created separately around the same Jakarta value do not see each other's changes.
- Reading can update the nodes, but safely: several threads may read one tree of Jakarta wrappers at once, as long as none of them changes it.

### Unmodifiable views
JsonValueBase, JsonObjectBase and JsonArrayBase have no methods that change data, but the values every implementation hands out are JsonValueCore wrappers, which can be cast back or changed through their children. To hand a value to code that must not change it, wrap it in an unmodifiable view (since 3.2.0):
```java
JsonValueCore<?> value = jsonCore.parse("{\"a\":{\"b\":1}}");
UnmodifiableJsonValue view = JsonValueUtils.unmodifiableValue(value);
UnmodifiableJsonObject a = view.asObject().get("a").asObject(); // children are views too
// A view is no JsonValueCore and has no getSource(), so it cannot be cast back or unwrapped
```
- Like Collections#unmodifiableList, it is a view, not a copy: nothing can be changed through the view or through any value it hands out, but changes made through the wrapped value show in it. To get a value nobody can change, wrap a copy, e.g. `JsonValueUtils.unmodifiableValue(jsonCore.parse(value.toJson()))`.
- A view is equal to whatever the wrapped value is equal to, in both directions, with the same hashCode. As between the implementations themselves, only values of the same JSON library can be equal.
- `toJson()` writes as the wrapped value does. `JsonCore#toJson(JsonValueBase)` writes a view with the settings of the core (Jackson ObjectMapper, Gson), as it does the wrapped value. `JsonPrinter#minimalPrint(JsonValueBase)` prints it with no JSON library.
- Reading a view from several threads at once is safe whenever reading the wrapped value is.
- A view is no JsonSource, so it cannot be set into or added to a JsonObjectCore or JsonArrayCore. To put its data into a tree, parse it: `jsonCore.parse(view.toJson())`.
- `JsonValueUtils.unmodifiableValue` wraps `asValue()` of the given value, so a value view of an object compares as the value wrapper of it: as the value and object wrappers of one JSON object are not equal, neither are their views.
### JsonCore
```java
public interface JsonCore<JVC extends JsonValueCore<?>> {

  JsonValueCore<JVC> parse(String json);

  JsonValueCore<JVC> parse(Reader jsonReader) throws IOException;

  default String toJson(JsonValueCore<?> jsonValue) {
    return jsonValue.toJson();
  }

  default String toJson(JsonValueBase<?> jsonValue) {
    if (jsonValue instanceof JsonValueCore<?> value) return toJson(value);
    return jsonValue.toJson();
  }

}
```

### JsonValueBase
```java
public interface JsonValueBase<JVB extends JsonValueBase<?>> extends Jsonable {

  public boolean isObject();

  public boolean isArray();

  public boolean isString();

  public boolean isBoolean();

  public boolean isNumber();

  public boolean isNull();

  public JsonObjectBase<JVB> asObject();

  public JsonArrayBase<JVB> asArray();

  public JsonValueBase<JVB> asValue();

  public String asString();

  public boolean asBoolean();

  public int asInt();

  public long asLong();

  public BigInteger asBigInteger();

  public double asDouble();

  public BigDecimal asBigDecimal();

  default Number asNumber() {
    return JsonValueUtils.toJavaNumber(asBigDecimal());
  }

  default Object asNull() {
    return null;
  }

}
```

### JsonValueCore
```java
public interface JsonValueCore<JVC extends JsonValueCore<?>>
    extends JsonValueBase<JVC>, JsonSource {

  JsonObjectCore<JVC> asObject();

  JsonArrayCore<JVC> asArray();

  JsonValueCore<JVC> asValue();

}
```

### JsonArrayBase
```java
public interface JsonArrayBase<JVB extends JsonValueBase<?>>
    extends Iterable<JVB>, JsonValueBase<JVB> {

  JVB get(int index);

  int size();

  default boolean isEmpty() {
    return !iterator().hasNext();
  }

  default List<Object> toList() {
    return JsonValueUtils.toList(this);
  }
  
  default Stream<JVB> stream() {
    return StreamSupport.stream(spliterator(), false);
  }

}
```

### JsonArrayCore
```java
public interface JsonArrayCore<JVC extends JsonValueCore<?>>
    extends JsonArrayBase<JVC>, JsonValueCore<JVC> {

  void add(JsonSource jsonSource);

  void set(int index, JsonSource jsonSource);

  JVC remove(int index);

}
```

### JsonObjectBase
```java
public interface JsonObjectBase<JVB extends JsonValueBase<?>>
    extends Iterable<Entry<String, JVB>>, JsonValueBase<JVB> {

  Iterator<String> names();

  boolean contains(String name);

  JVB get(String name);

  int size();

  default boolean isEmpty() {
    return !iterator().hasNext();
  }

  default Map<String, Object> toMap() {
    return JsonValueUtils.toMap(this);
  }
  
  default Stream<Entry<String, JVB>> stream() {
    return StreamSupport.stream(spliterator(), false);
  }

}
```

### JsonObjectCore
```java
public interface JsonObjectCore<JVC extends JsonValueCore<?>>
    extends JsonObjectBase<JVC>, JsonValueCore<JVC> {

  void set(String name, JsonSource jsonSource);

  boolean remove(String name);

}
```
