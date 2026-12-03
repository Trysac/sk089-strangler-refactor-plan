package io.github.trysac.strangler_refactor_plan;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Command line entry point: {@code strangler seams <path>}. */
public final class Cli {
  private static final String USAGE = "usage: strangler seams <path> [options]\n";
  private static final String OPTIONS =
      "options: --target <package> --format json|md --max-lines N --fan-in N\n";
  private static final int DEFAULT_MAX_LINES = 1000;
  private static final int DEFAULT_FAN_IN = 10;

  private record Parsed(Path path, String target, boolean json, int maxLines, int fanIn) {}

  private Cli() {}

  /**
   * Process entry point; exits with 0 (no findings), 1 (findings) or 2 (usage error).
   *
   * @param args command line arguments
   */
  public static void main(String[] args) {
    PrintStream out = new PrintStream(System.out, false, StandardCharsets.UTF_8);
    PrintStream err = new PrintStream(System.err, false, StandardCharsets.UTF_8);
    int code = run(args, out, err);
    out.flush();
    err.flush();
    System.exit(code);
  }

  /**
   * Runs the command and returns its exit code without terminating the process.
   *
   * @param args command line arguments
   * @param out stream receiving the report
   * @param err stream receiving usage errors
   * @return 0 without findings, 1 with findings, 2 on a usage error
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    try {
      if (args.length > 0 && (args[0].equals("--help") || args[0].equals("-h"))) {
        out.print(USAGE);
        out.print(OPTIONS);
        return 0;
      }
      Parsed p = parse(args);
      Analyzer.Options options = new Analyzer.Options(p.target(), p.maxLines(), p.fanIn());
      Analyzer.Report report = Analyzer.analyze(p.path(), options);
      out.print(p.json() ? Render.json(report) : Render.md(report));
      return report.findings().isEmpty() ? 0 : 1;
    } catch (StranglerException e) {
      err.print("strangler: " + e.getMessage() + " [" + e.code() + "]\n");
      err.print(USAGE);
      err.print(OPTIONS);
      return 2;
    }
  }

  private static StranglerException usage(String message) {
    return new StranglerException("usage", message);
  }

  private static int positive(String flag, String value) {
    try {
      int n = Integer.parseInt(value);
      if (n < 1) {
        throw usage(flag + " must be a positive integer");
      }
      return n;
    } catch (NumberFormatException e) {
      throw usage(flag + " must be a positive integer");
    }
  }

  private static Parsed parse(String[] args) {
    if (args.length == 0 || !args[0].equals("seams")) {
      throw usage("expected the command: seams");
    }
    String path = null;
    String target = null;
    String format = "json";
    int max = DEFAULT_MAX_LINES;
    int fan = DEFAULT_FAN_IN;
    int i = 1;
    while (i < args.length) {
      String a = args[i];
      if (a.equals("--target")
          || a.equals("--format")
          || a.equals("--max-lines")
          || a.equals("--fan-in")) {
        if (i + 1 >= args.length) {
          throw usage("missing value for " + a);
        }
        String v = args[i + 1];
        i += 2;
        switch (a) {
          case "--target" -> target = v;
          case "--format" -> format = v;
          case "--max-lines" -> max = positive(a, v);
          default -> fan = positive(a, v);
        }
      } else if (a.startsWith("--")) {
        throw usage("unknown flag: " + Analyzer.clip(a, 40));
      } else if (path != null) {
        throw usage("only one path is accepted");
      } else {
        path = a;
        i++;
      }
    }
    if (path == null) {
      throw usage("missing <path>");
    }
    if (!format.equals("json") && !format.equals("md")) {
      throw usage("--format must be json or md");
    }
    try {
      return new Parsed(Path.of(path), target, format.equals("json"), max, fan);
    } catch (InvalidPathException e) {
      throw usage("invalid path");
    }
  }
}
