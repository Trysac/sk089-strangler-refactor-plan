# Architecture

## Purpose

`io.github.trysac:strangler-refactor-plan` provides the `strangler seams` command, a Java CLI with no runtime dependencies. It scans Java sources and Markdown plans as text, ranks coupling of Java types and reports six rules (SK089-R01 to SK089-R06).

## Shape

```text
Cli (public entry, argument parsing, exit codes)
  +-- Analyzer (package-private: file walk, parsing, rules, coupling)
  |     +-- Mask (blanks comments and literals, keeps offsets and line breaks)
  +-- Render (JSON and Markdown output)

Text (public, pure string helper)
StranglerException, BlankInputException (public errors)
```

- **Public API**: `Cli`, `Text`, `StranglerException` and `BlankInputException`. `Analyzer`, `Mask` and `Render` are package-private.
- **Errors**: CLI usage and I/O problems become `StranglerException` and exit code 2; `Text.normalize` throws `BlankInputException` for blank input and `NullPointerException` for null.
- **Side effects**: `Cli.main` writes to standard output and error and exits; `Cli.run` writes only to the streams it receives. `Analyzer` reads files under the given path and writes a note to standard error for oversized files. Nothing is executed, no network is used and no environment variable is read.
- **Determinism**: files are sorted by relative path, findings by file, line, rule and message, and coupling by fan-in, lines and file.

## Quality contract

Verification is done with `mvn test`; see [TESTING.md](TESTING.md).

## Decisions

No decision records are part of this snapshot. The text-scanning design is the main decision: the analyzer does not compile or execute the code it reads.
