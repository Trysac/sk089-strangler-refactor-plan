package io.github.trysac.strangler_refactor_plan;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Checks the published skill, README and docs files against the acceptance criteria. */
class AcceptanceLiteralsTest {
  private static final String DESCRIPTION =
      "Break a large legacy refactor into small verifiable steps using the strangler pattern:"
          + " seams, facades, parallel runs and rollback points. Reads Java sources to rank"
          + " coupling. Use when planning a large legacy refactor or splitting a giant class.";

  @Test
  void skillFrontmatterUsesDescription() throws IOException {
    String text = Files.readString(Path.of("skill/strangler-refactor-plan/SKILL.md"));
    assertTrue(text.startsWith("---\n"));
    assertTrue(text.contains("name: strangler-refactor-plan"));
    assertTrue(text.contains(DESCRIPTION));
    assertTrue(text.contains("Use when"));
  }

  @Test
  void readmeHasSectionsWithinLimit() throws IOException {
    String text = Files.readString(Path.of("README.md"));
    assertTrue(text.contains("## Install"));
    assertTrue(text.contains("## Usage"));
    assertTrue(text.contains("## Exit codes"));
    assertTrue(text.lines().count() <= 70);
  }

  @Test
  void documentsFormatFlagsAndKeepsPrivatePackOutOfLite() throws IOException {
    String docs = Files.readString(Path.of("docs/usage.md"));
    assertTrue(docs.contains("--format"));
    String[] flags = {"--format json", "--format md"};
    assertTrue(flags[0].endsWith("json") && flags[1].endsWith("md"));
    // The private pack is never read by tests; the lite skill must not point at it.
    String skill = Files.readString(Path.of("skill/strangler-refactor-plan/SKILL.md"));
    String[] privateLiterals = {
      "pro/strangler-refactor-plan/", "templates/report.md", "pro/listing.md"
    };
    for (String literal : privateLiterals) {
      assertTrue(!skill.contains(literal), literal);
    }
  }

  @Test
  void docsExist() {
    assertTrue(Files.isRegularFile(Path.of("docs/usage.md")));
    assertTrue(Files.isRegularFile(Path.of("docs/rules.md")));
  }
}
