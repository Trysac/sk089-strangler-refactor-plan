package io.github.trysac.strangler_refactor_plan;

/** Renders an analysis report as JSON or Markdown with a stable layout. */
final class Render {
  private Render() {}

  static String q(String s) {
    StringBuilder b = new StringBuilder("\"");
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '"' || c == '\\') {
        b.append('\\').append(c);
      } else if (c < 0x20) {
        b.append(String.format("\\u%04x", (int) c));
      } else {
        b.append(c);
      }
    }
    return b.append('"').toString();
  }

  static String json(Analyzer.Report r) {
    StringBuilder b = new StringBuilder("{\"findings\":[");
    for (int i = 0; i < r.findings().size(); i++) {
      Analyzer.Finding f = r.findings().get(i);
      if (i > 0) {
        b.append(',');
      }
      b.append("{\"rule\":").append(q(f.rule()));
      b.append(",\"file\":").append(q(f.file()));
      b.append(",\"line\":").append(f.line());
      b.append(",\"message\":").append(q(f.message())).append('}');
    }
    b.append("],\"coupling\":[");
    for (int i = 0; i < r.coupling().size(); i++) {
      Analyzer.Coupling c = r.coupling().get(i);
      if (i > 0) {
        b.append(',');
      }
      b.append("{\"type\":").append(q(c.type()));
      b.append(",\"file\":").append(q(c.file()));
      b.append(",\"lines\":").append(c.lines());
      b.append(",\"fanIn\":").append(c.fanIn()).append('}');
    }
    b.append("],\"summary\":{\"files\":").append(r.files());
    b.append(",\"findings\":").append(r.findings().size()).append("}}\n");
    return b.toString();
  }

  static String md(Analyzer.Report r) {
    StringBuilder b = new StringBuilder("# Strangler seams report\n\n");
    b.append("Files analyzed: ").append(r.files()).append('\n');
    b.append("Findings: ").append(r.findings().size()).append("\n\n");
    b.append("## Findings\n\n");
    if (r.findings().isEmpty()) {
      b.append("None.\n");
    }
    for (Analyzer.Finding f : r.findings()) {
      b.append("- `").append(f.file()).append(':').append(f.line()).append("` ");
      b.append("**").append(f.rule()).append("** ").append(f.message()).append('\n');
    }
    b.append("\n## Coupling ranking\n\n");
    b.append("| Type | File | Lines | Fan-in |\n|---|---|---|---|\n");
    for (Analyzer.Coupling c : r.coupling()) {
      b.append("| ").append(c.type()).append(" | ").append(c.file());
      b.append(" | ").append(c.lines()).append(" | ").append(c.fanIn()).append(" |\n");
    }
    return b.toString();
  }
}
