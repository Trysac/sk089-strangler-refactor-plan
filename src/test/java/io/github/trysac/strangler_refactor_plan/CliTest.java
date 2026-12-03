package io.github.trysac.strangler_refactor_plan;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end tests of the strangler CLI. */
class CliTest {
  @TempDir Path dir;

  record Result(int code, String out, String err) {}

  Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    PrintStream o = new PrintStream(out, true, UTF_8);
    PrintStream e = new PrintStream(err, true, UTF_8);
    int code = Cli.run(args, o, e);
    o.flush();
    e.flush();
    return new Result(code, out.toString(UTF_8), err.toString(UTF_8));
  }

  void write(String rel, String content) throws IOException {
    Path file = dir.resolve(rel);
    Files.createDirectories(file.getParent());
    Files.writeString(file, content);
  }

  static String bigClass(String pkg, String name, int fields) {
    StringBuilder b = new StringBuilder();
    b.append("package ").append(pkg).append(";\n\n");
    b.append("public class ").append(name).append(" {\n");
    for (int i = 0; i < fields; i++) {
      b.append("  int f").append(i).append(";\n");
    }
    return b.append("}\n").toString();
  }

  void writeDependents(int count) throws IOException {
    for (int i = 0; i < count; i++) {
      String body = "package com.acme.users;\nclass User" + i + " { Core c; }\n";
      write("users/User" + i + ".java", body);
    }
  }

  void assertUsage(String... args) {
    Result r = run(args);
    assertEquals(2, r.code());
    assertTrue(r.err().startsWith("strangler: "));
  }

  @Test
  void largeClassReportsR01() throws IOException {
    write("big/Big.java", bigClass("com.acme.core", "Big", 2000));
    Result r = run("seams", dir.toString(), "--format", "json");
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R01"));
  }

  @Test
  void smallModuleExitsZero() throws IOException {
    write("small/Small.java", bigClass("com.acme.core", "Small", 10));
    Result r = run("seams", dir.toString());
    assertEquals(0, r.code());
    assertTrue(r.out().contains("\"findings\":[]"));
  }

  @Test
  void customLineLimitIsHonoured() throws IOException {
    write("small/Small.java", bigClass("com.acme.core", "Small", 10));
    assertEquals(1, run("seams", dir.toString(), "--max-lines", "5").code());
  }

  @Test
  void manyDependentsWithoutInterfaceReportR02() throws IOException {
    write("core/Core.java", "package com.acme.core;\npublic class Core {}\n");
    writeDependents(30);
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R02"));
    assertTrue(r.out().contains("\"fanIn\":30"));
  }

  @Test
  void classWithInterfaceOrFewDependentsHasNoR02() throws IOException {
    String core = "package com.acme.core;\npublic class Core implements Runnable {\n";
    write("core/Core.java", core + "  public void run() {}\n}\n");
    writeDependents(30);
    assertEquals(0, run("seams", dir.toString()).code());
    write("core/Core.java", "package com.acme.core;\npublic class Core {}\n");
    assertEquals(0, run("seams", dir.toString(), "--fan-in", "31").code());
    assertEquals(1, run("seams", dir.toString(), "--fan-in", "3").code());
  }

  @Test
  void foreignTableAccessReportsR03() throws IOException {
    String body = "class Repo { String q = \"SELECT * FROM orders.items WHERE id = 1\"; }\n";
    write("Repo.java", "package com.acme.billing;\n" + body);
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R03"));
    assertTrue(r.out().contains("orders.items"));
  }

  @Test
  void textBlockSqlReportsR03() throws IOException {
    String body =
        "class Repo { String q = \"\"\"\n  SELECT a\n  JOIN orders.items i\n  \"\"\"; }\n";
    write("Repo.java", "package com.acme.billing;\n" + body);
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("\"line\":4"));
  }

  @Test
  void ownSchemaSharedSchemaAndPlainTablesAreFine() throws IOException {
    String own = "SELECT * FROM billing.invoices";
    String shared = "SELECT 1 FROM dbo.x";
    String plain = "SELECT * FROM invoices";
    String body = "class Repo { String a = \"" + own + "\"; String b = \"" + shared + "\"; ";
    write("Repo.java", "package com.acme.billing;\n" + body + "String c = \"" + plain + "\"; }\n");
    write("NoPkg.java", "class NoPkg { String a = \"FROM orders.items\"; }\n");
    assertEquals(0, run("seams", dir.toString()).code());
  }

  @Test
  void staticSingletonReportsR04() throws IOException {
    String a = "class Config { private static Config instance;\n";
    write("Config.java", a + "  static Config getInstance() { return instance; } }\n");
    write("Reg.java", "class Reg { static final Reg INSTANCE = new Reg(); }\n");
    write("Lazy.java", "class Lazy { private static volatile Lazy instance; }\n");
    Result r = run("seams", dir.toString(), "--format", "md");
    assertEquals(1, r.code());
    assertTrue(r.out().contains("**SK089-R04** Config"));
    assertTrue(r.out().contains("**SK089-R04** Reg"));
    assertTrue(r.out().contains("**SK089-R04** Lazy"));
  }

  @Test
  void plainClassAndCommentedSingletonAreFine() throws IOException {
    write("Plain.java", "class Plain { int x; }\n");
    write(
        "Doc.java",
        "class Doc {\n  // static Doc getInstance() { }\n  String s = \"static Doc getInstance(\";\n}\n");
    write("Const.java", "class Const { private static final int instance = 1; }\n");
    assertEquals(0, run("seams", dir.toString()).code());
  }

  @Test
  void stepWithoutVerificationReportsR05() throws IOException {
    write("plan.md", "## Step 1: Extract facade\n- Rollback: revert the commit\n");
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R05"));
    assertFalse(r.out().contains("SK089-R06"));
  }

  @Test
  void stepWithoutRollbackReportsR06() throws IOException {
    write("plan.md", "## Step 1: Extract facade\n- Verify: mvn test\n");
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R06"));
    assertFalse(r.out().contains("SK089-R05"));
  }

  @Test
  void emptyVerifyAndLaterHeadingDoNotCount() throws IOException {
    StringBuilder p = new StringBuilder();
    p.append("## Step 1: One\nVerify:\n- Rollback: undo\n");
    p.append("## Notes\n- Verify: later\n");
    write("plan.md", p.toString());
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("SK089-R05"));
  }

  @Test
  void completePlanHasNoFindings() throws IOException {
    StringBuilder p = new StringBuilder("# Plan\n\n## Step 1: Extract facade\n");
    p.append("```sh\n# run the suite\nmvn test\n```\n");
    p.append("**Verify:** mvn test\n**Rollback:** revert the commit\n\n");
    p.append("## Step 2: Route traffic\n- Verify: mvn verify\n- Rollback: flip the switch\n");
    write("plan.md", p.toString());
    write("README.md", "# Title\nNo steps here.\n");
    Result r = run("seams", dir.toString());
    assertEquals(0, r.code());
    assertTrue(r.out().contains("\"findings\":0"));
  }

  @Test
  void jsonEscapesSpecialCharacters() throws IOException {
    String title = "## Step 1: say \"hi\" \\ a\tb" + (char) 1 + "\n";
    write("plan.md", title);
    Result r = run("seams", dir.toString());
    assertTrue(r.out().contains("say \\\"hi\\\" \\\\ a\\u0009b\\u0001"));
  }

  @Test
  void markdownFormatListsFindingsAndRanking() throws IOException {
    write("core/Core.java", "package com.acme.core;\npublic class Core {}\n");
    writeDependents(12);
    Result r = run("seams", dir.toString(), "--format", "md");
    assertEquals(1, r.code());
    assertTrue(r.out().contains("## Findings"));
    assertTrue(r.out().contains("| Type | File | Lines | Fan-in |"));
    assertTrue(r.out().contains("| Core | core/Core.java | 2 | 12 |"));
    Result clean = run("seams", dir.toString(), "--format", "md", "--fan-in", "99");
    assertEquals(0, clean.code());
    assertTrue(clean.out().contains("None."));
  }

  @Test
  void outputIsByteIdenticalAcrossTwoRuns() throws IOException {
    write("big/Big.java", bigClass("com.acme.core", "Big", 1500));
    write("Config.java", "class Config { static Config getInstance() { return null; } }\n");
    write("plan.md", "## Step 1: x\n");
    assertEquals(run("seams", dir.toString()).out(), run("seams", dir.toString()).out());
    Result a = run("seams", dir.toString(), "--format", "md");
    assertEquals(a.out(), run("seams", dir.toString(), "--format", "md").out());
  }

  @Test
  void targetRestrictsTheAnalysedPackage() throws IOException {
    write("core/Big.java", bigClass("com.acme.core", "Big", 1100));
    write("legacy/Old.java", bigClass("com.acme.legacy", "Old", 1100));
    Result r = run("seams", dir.toString(), "--target", "com.acme.core");
    assertEquals(1, r.code());
    assertTrue(r.out().contains("core/Big.java"));
    assertFalse(r.out().contains("Old.java"));
    assertEquals(0, run("seams", dir.toString(), "--target", "com.acme.none").code());
  }

  @Test
  void singleFileAndIgnoredLocations() throws IOException {
    write("Big.java", bigClass("com.acme.core", "Big", 1100));
    assertEquals(1, run("seams", dir.resolve("Big.java").toString()).code());
    Files.delete(dir.resolve("Big.java"));
    write("target/Big.java", bigClass("com.acme.core", "Big", 1100));
    write("notes.txt", "ignored\n");
    write("NoType.java", "// nothing declared\n");
    assertEquals(0, run("seams", dir.toString()).code());
  }

  @Test
  void oversizedFileIsSkipped() throws IOException {
    write("Huge.java", "a".repeat(2_000_001));
    Result r = run("seams", dir.toString());
    assertEquals(0, r.code());
  }

  @Test
  void singletonForms() throws IOException {
    write(
        "a/A.java",
        "package a;\nclass A { static synchronized A getInstance() { return null; } }\n");
    write("b/B.java", "package b;\nclass B { private static final B instance = new B(); }\n");
    write("c/C.java", "package c;\nenum C { INSTANCE; }\n");
    Result r = run("seams", dir.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("a/A.java"));
    assertTrue(r.out().contains("b/B.java"));
    assertTrue(r.out().contains("c/C.java"));
  }

  @Test
  void docsAreNotPlans() throws IOException {
    write("CHANGELOG.md", "## Step one\n");
    assertEquals(0, run("seams", dir.toString()).code());
  }

  @Test
  void usageErrorsExitTwo() {
    assertUsage();
    assertUsage("scan", dir.toString());
    assertUsage("seams");
    assertUsage("seams", dir.toString(), "--format", "xml");
    assertUsage("seams", dir.toString(), "--bogus");
    assertUsage("seams", dir.toString(), "--target");
    assertUsage("seams", dir.toString(), "--max-lines", "abc");
    assertUsage("seams", dir.toString(), "--fan-in", "0");
    assertUsage("seams", dir.toString(), "extra");
    assertUsage("seams", dir.resolve("missing").toString());
    assertUsage("seams", dir.toString() + (char) 0);
  }

  @Test
  void helpExitsZero() {
    Result r = run("--help");
    assertEquals(0, r.code());
    assertTrue(r.out().contains("usage: strangler"));
  }
}
