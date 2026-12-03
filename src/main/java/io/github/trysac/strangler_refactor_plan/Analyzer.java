package io.github.trysac.strangler_refactor_plan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Text-based coupling analysis of Java sources and Markdown plans; nothing is compiled. */
final class Analyzer {
  static final int MAX_FILES = 5000;
  static final long MAX_BYTES = 2_000_000L;
  private static final int MAX_DEPTH = 64;
  private static final int MAX_COUPLING = 20;
  private static final Set<String> SKIPPED_DIRS = Set.of(".git", "target", "node_modules");
  private static final Set<String> SHARED_SCHEMAS = Set.of("dbo", "public");
  private static final Pattern DECL =
      Pattern.compile("\\b(class|interface|enum|record)\\s+([A-Za-z_$][\\w$]*)");
  private static final Pattern PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");
  private static final Pattern IMPLEMENTS = Pattern.compile("\\bimplements\\b");
  private static final Pattern SINGLETON =
      Pattern.compile(
          "\\bstatic\\s+(?:synchronized\\s+|final\\s+)*[\\w<>.\\[\\]]+\\s+getInstance\\s*\\("
              + "|\\bstatic\\s+final\\s+[\\w<>.]+\\s+INSTANCE\\s*="
              + "|\\bprivate\\s+static\\s+(?:final\\s+)?(?:volatile\\s+)?[\\w<>.]+\\s+"
              + "(?:instance|INSTANCE)\\s*=\\s*new\\b"
              + "|\\bprivate\\s+static\\s+(?:volatile\\s+)?[\\w<>.]+\\s+instance\\b"
              + "|\\benum\\s+\\w+\\s*\\{\\s*(?:INSTANCE|instance)\\s*[;,}]");
  private static final Pattern SQL =
      Pattern.compile("(?i)\\b(?:from|join|into|update)\\s+([a-z_]\\w*)\\.([a-z_]\\w*)");
  private static final Pattern STEP = Pattern.compile("(?i)^#{2,4}\\s+(step\\b.*)$");
  private static final Pattern VERIFY = Pattern.compile("(?i)^\\s*(?:-\\s+)?verify\\s*:\\s*\\S.*$");
  private static final Pattern ROLLBACK =
      Pattern.compile("(?i)^\\s*(?:-\\s+)?rollback\\s*:\\s*\\S.*$");

  /** Analysis settings. */
  record Options(String target, int maxLines, int fanIn) {}

  /** One rule violation. */
  record Finding(String rule, String file, int line, String message) {}

  /** One row of the coupling ranking. */
  record Coupling(String type, String file, int lines, int fanIn) {}

  /** Analysis result. */
  record Report(List<Finding> findings, List<Coupling> coupling, int files) {}

  private record Head(String pkg, String name, String kind, boolean impl, int line) {}

  private record Source(String rel, String code, String literals, int lines, Head head) {}

  private Analyzer() {}

  static String clip(String s, int max) {
    return s.length() > max ? s.substring(0, max) + "..." : s;
  }

  static Report analyze(Path root, Options options) {
    Path abs = root.toAbsolutePath().normalize();
    Path base;
    List<Path> files;
    boolean single = Files.isRegularFile(abs);
    if (single) {
      base = Objects.requireNonNullElse(abs.getParent(), abs);
      files = List.of(abs);
    } else if (Files.isDirectory(abs)) {
      base = abs;
      files = listFiles(abs);
    } else {
      throw new StranglerException("usage", "path not found: " + clip(root.toString(), 80));
    }
    List<Path> ordered = files.stream().sorted(Comparator.comparing(p -> rel(base, p))).toList();
    List<Source> sources = new ArrayList<>();
    List<Finding> findings = new ArrayList<>();
    for (Path p : ordered) {
      String rel = rel(base, p);
      String raw = read(p);
      if (raw == null) {
        continue;
      }
      if (rel.endsWith(".java")) {
        Source s = parse(rel, p.getFileName().toString(), raw);
        if (s != null) {
          sources.add(s);
        }
      } else if (single || p.getFileName().toString().toLowerCase(Locale.ROOT).contains("plan")) {
        planFindings(rel, raw, findings);
      }
    }
    List<Coupling> coupling = new ArrayList<>();
    for (Source s : sources) {
      if (inScope(s.head().pkg(), options.target())) {
        int fan = fanIn(s, sources);
        coupling.add(new Coupling(s.head().name(), s.rel(), s.lines(), fan));
        sourceFindings(s, fan, options, findings);
      }
    }
    findings.sort(Analyzer::compare);
    coupling.sort(Analyzer::compareCoupling);
    List<Coupling> top = coupling.subList(0, Math.min(MAX_COUPLING, coupling.size()));
    List<Finding> unique = new ArrayList<>(new LinkedHashSet<>(findings));
    return new Report(List.copyOf(unique), List.copyOf(top), ordered.size());
  }

  private static int compare(Finding a, Finding b) {
    int c = a.file().compareTo(b.file());
    if (c == 0) {
      c = Integer.compare(a.line(), b.line());
    }
    if (c == 0) {
      c = a.rule().compareTo(b.rule());
    }
    if (c == 0) {
      c = a.message().compareTo(b.message());
    }
    return c;
  }

  private static int compareCoupling(Coupling a, Coupling b) {
    int c = Integer.compare(b.fanIn(), a.fanIn());
    if (c == 0) {
      c = Integer.compare(b.lines(), a.lines());
    }
    if (c == 0) {
      c = a.file().compareTo(b.file());
    }
    return c;
  }

  private static boolean inScope(String pkg, String target) {
    return target == null || pkg.equals(target) || pkg.startsWith(target + ".");
  }

  private static String rel(Path base, Path p) {
    return base.relativize(p).toString().replace(java.io.File.separatorChar, '/');
  }

  private static List<Path> listFiles(Path dir) {
    try (Stream<Path> walk = Files.walk(dir, MAX_DEPTH)) {
      List<Path> found = new ArrayList<>();
      walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
          .forEach(p -> collect(dir, p, found));
      return found;
    } catch (IOException | UncheckedIOException e) {
      throw new StranglerException("io", "cannot list directory");
    }
  }

  private static void collect(Path dir, Path p, List<Path> found) {
    String name = p.getFileName().toString();
    if (!name.endsWith(".java") && !name.endsWith(".md")) {
      return;
    }
    Path rel = dir.relativize(p);
    for (int i = 0; i < rel.getNameCount() - 1; i++) {
      if (SKIPPED_DIRS.contains(rel.getName(i).toString())) {
        return;
      }
    }
    if (found.size() >= MAX_FILES) {
      return;
    }
    found.add(p);
  }

  private static String read(Path p) {
    try {
      if (Files.size(p) > MAX_BYTES) {
        String name = clip(p.getFileName().toString(), 80);
        System.err.println("strangler: skipped file over 2000000 bytes: " + name);
        return null;
      }
      return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new StranglerException(
          "io", "cannot read file: " + clip(p.getFileName().toString(), 80));
    }
  }

  private static int countLines(String raw) {
    int n = 0;
    for (int i = 0; i < raw.length(); i++) {
      if (raw.charAt(i) == '\n') {
        n++;
      }
    }
    boolean open = !raw.isEmpty() && raw.charAt(raw.length() - 1) != '\n';
    return open ? n + 1 : n;
  }

  static int lineAt(String s, int index) {
    int n = 1;
    for (int i = 0; i < index; i++) {
      if (s.charAt(i) == '\n') {
        n++;
      }
    }
    return n;
  }

  private static Source parse(String rel, String fileName, String raw) {
    String base = fileName.substring(0, fileName.length() - ".java".length());
    String code = Mask.mask(raw, Mask.CODE);
    MatchResult first = null;
    MatchResult pick = null;
    Matcher m = DECL.matcher(code);
    while (pick == null && m.find()) {
      MatchResult r = m.toMatchResult();
      first = first == null ? r : first;
      pick = r.group(2).equals(base) ? r : null;
    }
    MatchResult chosen = pick == null ? first : pick;
    if (chosen == null) {
      return null;
    }
    int brace = code.indexOf('{', chosen.end());
    int end = brace < 0 ? code.length() : brace;
    boolean impl = IMPLEMENTS.matcher(code.substring(chosen.start(), end)).find();
    Matcher pm = PACKAGE.matcher(code);
    String pkg = pm.find() ? pm.group(1) : "";
    int line = lineAt(code, chosen.start());
    Head head = new Head(pkg, chosen.group(2), chosen.group(1), impl, line);
    String literals = Mask.mask(raw, Mask.STRINGS);
    return new Source(rel, code, literals, countLines(raw), head);
  }

  private static int fanIn(Source s, List<Source> all) {
    Pattern use = Pattern.compile("\\b" + Pattern.quote(s.head().name()) + "\\b");
    int n = 0;
    for (Source other : all) {
      if (!other.rel().equals(s.rel()) && use.matcher(other.code()).find()) {
        n++;
      }
    }
    return n;
  }

  private static void sourceFindings(Source s, int fan, Options o, List<Finding> out) {
    Head h = s.head();
    if (s.lines() > o.maxLines()) {
      String msg = h.name() + " has " + s.lines() + " lines (limit " + o.maxLines() + ")";
      out.add(new Finding("SK089-R01", s.rel(), h.line(), msg));
    }
    if (h.kind().equals("class") && !h.impl() && fan >= o.fanIn()) {
      String msg = h.name() + " has " + fan + " dependents and implements no interface";
      out.add(new Finding("SK089-R02", s.rel(), h.line(), msg));
    }
    sqlFindings(s, out);
    Matcher m = SINGLETON.matcher(s.code());
    if (m.find()) {
      String msg = h.name() + " holds a static singleton that blocks substitution";
      out.add(new Finding("SK089-R04", s.rel(), lineAt(s.code(), m.start()), msg));
    }
  }

  private static void sqlFindings(Source s, List<Finding> out) {
    String pkg = s.head().pkg();
    if (pkg.isEmpty()) {
      return;
    }
    String own = pkg.substring(pkg.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    Matcher sql = SQL.matcher(s.literals());
    while (sql.find()) {
      String schema = sql.group(1).toLowerCase(Locale.ROOT);
      if (schema.equals(own) || SHARED_SCHEMAS.contains(schema)) {
        continue;
      }
      String table = sql.group(1) + "." + sql.group(2);
      String msg = "direct access to table " + table + " owned by another module";
      out.add(new Finding("SK089-R03", s.rel(), lineAt(s.literals(), sql.start()), msg));
    }
  }

  private static void planFindings(String rel, String raw, List<Finding> out) {
    List<String> lines = raw.lines().toList();
    int i = 0;
    while (i < lines.size()) {
      Matcher step = STEP.matcher(lines.get(i));
      if (!step.matches()) {
        i++;
        continue;
      }
      int start = i + 1;
      boolean verify = false;
      boolean rollback = false;
      boolean fence = false;
      i++;
      while (i < lines.size()) {
        String line = lines.get(i);
        if (line.stripLeading().startsWith("```")) {
          fence = !fence;
        } else if (!fence && line.startsWith("#")) {
          break;
        }
        String plain = line.replace("*", "");
        verify = verify || VERIFY.matcher(plain).matches();
        rollback = rollback || ROLLBACK.matcher(plain).matches();
        i++;
      }
      String title = clip(step.group(1).strip(), 60);
      if (!verify) {
        String msg = "step \"" + title + "\" has no verification command";
        out.add(new Finding("SK089-R05", rel, start, msg));
      }
      if (!rollback) {
        String msg = "step \"" + title + "\" declares no rollback point";
        out.add(new Finding("SK089-R06", rel, start, msg));
      }
    }
  }
}
