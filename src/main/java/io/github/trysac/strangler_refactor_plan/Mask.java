package io.github.trysac.strangler_refactor_plan;

/** Blanks comments, string literals or code of Java text while keeping offsets and line breaks. */
final class Mask {
  /** Keep code, blank comments and literals. */
  static final int CODE = 0;

  /** Keep code and literals, blank comments. */
  static final int ALL = 1;

  /** Keep only literals, blank comments and code. */
  static final int STRINGS = 2;

  private Mask() {}

  static String mask(String s, int mode) {
    int n = s.length();
    StringBuilder b = new StringBuilder(n);
    int i = 0;
    while (i < n) {
      char c = s.charAt(i);
      if (s.startsWith("//", i)) {
        int end = s.indexOf('\n', i);
        end = end < 0 ? n : end;
        emit(b, s, i, end, false);
        i = end;
      } else if (s.startsWith("/*", i)) {
        int end = s.indexOf("*/", i + 2);
        end = end < 0 ? n : end + 2;
        emit(b, s, i, end, false);
        i = end;
      } else if (s.startsWith("\"\"\"", i)) {
        int end = textBlockEnd(s, i + 3);
        emit(b, s, i, end, mode != CODE);
        i = end;
      } else if (c == '"' || c == '\'') {
        int end = literalEnd(s, i, c);
        emit(b, s, i, end, mode != CODE);
        i = end;
      } else {
        emit(b, s, i, i + 1, mode != STRINGS);
        i++;
      }
    }
    return b.toString();
  }

  private static void emit(StringBuilder b, String s, int from, int to, boolean keep) {
    for (int k = from; k < to; k++) {
      char c = s.charAt(k);
      boolean lineBreak = c == '\n' || c == '\r';
      b.append(keep || lineBreak ? c : ' ');
    }
  }

  private static int textBlockEnd(String s, int from) {
    int n = s.length();
    int k = from;
    while (k < n) {
      if (s.charAt(k) == '\\') {
        k += 2;
      } else if (s.startsWith("\"\"\"", k)) {
        return k + 3;
      } else {
        k++;
      }
    }
    return n;
  }

  private static int literalEnd(String s, int from, char quote) {
    int n = s.length();
    int k = from + 1;
    while (k < n) {
      char c = s.charAt(k);
      if (c == '\\') {
        k += 2;
      } else if (c == quote) {
        return k + 1;
      } else if (c == '\n') {
        return k;
      } else {
        k++;
      }
    }
    return n;
  }
}
