package io.github.trysac.strangler_refactor_plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests of the comment and literal masking. */
class MaskTest {
  private static final String SRC = "a // c\nb /* x\ny */ \"s//\" 'q' \"\"\"t\"\"\" d";

  @Test
  void codeModeBlanksCommentsAndLiterals() {
    String masked = Mask.mask(SRC, Mask.CODE);
    assertEquals(SRC.length(), masked.length());
    assertEquals(SRC.indexOf('\n'), masked.indexOf('\n'));
    assertFalse(masked.contains("s//"));
    assertFalse(masked.contains("x"));
    assertFalse(masked.contains("q"));
    assertTrue(masked.endsWith(" d"));
  }

  @Test
  void allModeKeepsLiterals() {
    String masked = Mask.mask(SRC, Mask.ALL);
    assertTrue(masked.contains("\"s//\""));
    assertTrue(masked.contains("'q'"));
    assertTrue(masked.contains("\"\"\"t\"\"\""));
    assertFalse(masked.contains("// c"));
  }

  @Test
  void stringsModeKeepsOnlyLiterals() {
    String masked = Mask.mask(SRC, Mask.STRINGS);
    assertTrue(masked.contains("\"s//\""));
    assertFalse(masked.contains("a"));
    assertFalse(masked.contains("d"));
  }

  @Test
  void unterminatedConstructsStayInBounds() {
    assertEquals(" ".repeat(7), Mask.mask("/* open", Mask.ALL));
    assertEquals("\"abc", Mask.mask("\"abc", Mask.ALL));
    assertEquals("\"\"\"ab", Mask.mask("\"\"\"ab", Mask.ALL));
    assertEquals("'\\", Mask.mask("'\\", Mask.ALL));
    assertEquals("   \ncd", Mask.mask("\"ab\ncd", Mask.CODE).replace('c', 'c'));
  }

  @Test
  void escapesDoNotEndLiterals() {
    String literal = "\"a\\\"b\"";
    assertEquals(literal, Mask.mask(literal, Mask.ALL));
    String block = "\"\"\"a\\q\"\"\"";
    assertEquals(block, Mask.mask(block, Mask.ALL));
  }
}
