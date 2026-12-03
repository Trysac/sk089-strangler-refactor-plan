# strangler-refactor-plan

Legacy Java modules are often replaced in one big-bang change, which leaves long-lived branches. This CLI measures coupling in Java sources by text scanning (nothing is compiled) and checks a Markdown refactor plan for a verification command and a rollback point on every step, so the refactor can proceed in small verifiable steps. Use when planning a large legacy refactor or splitting a giant class.

The repository ships a free Lite agent skill in `skill/strangler-refactor-plan/` that works without building the CLI.

## Install

Requires Java 21 and Maven.

```sh
mvn -q package
java -cp target/classes io.github.trysac.strangler_refactor_plan.Cli --help
```

## Usage

```sh
java -cp target/classes io.github.trysac.strangler_refactor_plan.Cli seams <path> [--target <package>] [--format json|md] [--max-lines N] [--fan-in N]
```

Calling the library from Java:

```java
import io.github.trysac.strangler_refactor_plan.Cli;

public class Plan {
  public static void main(String[] args) {
    int code = Cli.run(new String[] {"seams", "src/main/java", "--format", "md"}, System.out, System.err);
    System.exit(code);
  }
}
```

## Public API

- `Cli.main(String[])` runs the command and exits with the code below.
- `Cli.run(String[] args, PrintStream out, PrintStream err)` returns the exit code without exiting the process.
- `Text.normalize(String)` trims and lower-cases text; it throws `BlankInputException` (an `IllegalArgumentException`) when nothing is left, and `NullPointerException` for null.
- `StranglerException` (a `RuntimeException`) carries a stable `code()` of `usage` or `io`.

Options: `--target` limits the analysis to a package and its subpackages (default: all); `--format` selects `json` (default) or `md`; `--max-lines` sets the R01 line limit (default 1000); `--fan-in` sets the R02 dependent threshold (default 10).

Rules:

- SK089-R01: a class has more lines than `--max-lines`.
- SK089-R02: a non-interface class with at least `--fan-in` dependents implements no interface.
- SK089-R03: SQL `from`, `join`, `into` or `update` names a table of another module's schema (`dbo` and `public` are shared).
- SK089-R04: a static singleton pattern (`getInstance`, `INSTANCE`, static `instance` field, enum singleton).
- SK089-R05: a plan step has no `Verify:` line.
- SK089-R06: a plan step has no `Rollback:` line.

Limits: at most 5000 files are read; files over 2,000,000 bytes are skipped with a note on stderr; directories are walked to depth 64; `.git`, `target` and `node_modules` are skipped; the coupling ranking keeps the top 20 rows. Plans are Markdown files whose name contains 'plan' (or the single file given). The detection is heuristic text matching, not a compiler or parser.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | findings reported |
| 2 | usage error (bad flag, missing path, unreadable file) |

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model and limits.

## License

MIT.
