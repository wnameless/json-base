package com.github.wnameless.json.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TransformIteratorTest {

  TransformIterator<String, Integer> iter;

  @BeforeEach
  public void init() {
    iter = new TransformIterator<>(Arrays.asList("1", "2", "3").iterator(), Integer::valueOf);
  }

  @Test
  public void testConstructorException() {
    assertThrows(NullPointerException.class,
        () -> new TransformIterator<String, Integer>(Arrays.asList("1", "2", "3").iterator(),
            null));
    assertThrows(NullPointerException.class,
        () -> new TransformIterator<String, Integer>(null, Integer::valueOf));
  }

  @Test
  public void testRemoveIsNotSupported() {
    // Even when the given iterator supports remove: names() and the views rely on it
    List<String> source = new ArrayList<>(Arrays.asList("1", "2", "3"));
    TransformIterator<String, Integer> it =
        new TransformIterator<>(source.iterator(), Integer::valueOf);
    assertEquals(1, it.next());
    assertThrows(UnsupportedOperationException.class, it::remove);
    assertEquals(Arrays.asList("1", "2", "3"), source);
  }

  @Test
  public void testWildcardTypes() {
    // An iterator of a subtype of I and a function of a supertype of I to a subtype of O
    Function<Object, String> describe = o -> "<" + o + ">";
    TransformIterator<Number, CharSequence> it =
        new TransformIterator<>(Arrays.asList(1, 2).iterator(), describe);
    List<CharSequence> out = new ArrayList<>();
    it.forEachRemaining(out::add);
    assertEquals(Arrays.asList("<1>", "<2>"), out);
  }

  @Test
  public void testTransformResult() {
    List<Integer> ints = new ArrayList<>();
    iter.forEachRemaining(i -> ints.add(i));
    assertEquals(3, ints.size());
    assertEquals(Arrays.asList(1, 2, 3), ints);
  }

}
