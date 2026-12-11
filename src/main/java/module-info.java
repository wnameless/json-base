/**
 * Interfaces that describe common JSON data behaviors, plus wrapper implementations for Jackson 3,
 * Jackson 2, Gson, org.json and Jakarta JSON-P. Every JSON library is optional at runtime.
 */
module com.github.wnameless.json.base {
  requires static tools.jackson.databind;
  requires static com.fasterxml.jackson.core;
  requires static com.fasterxml.jackson.databind;
  requires static com.google.gson;
  requires static org.json;
  requires static jakarta.json;

  exports com.github.wnameless.json.base;
}
