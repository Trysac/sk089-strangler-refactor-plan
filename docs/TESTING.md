# Testing

## Running

```sh
mvn test
```

Run from the repository root: `AcceptanceLiteralsTest` reads `README.md` and the skill files by relative path.

## Policy

- Tests exercise the public API (`Cli.run`, `Text.normalize`) and the scanner through the CLI.
- Every rule has a positive case (a finding is reported) and a negative case (no finding) in `CliTest`.
- Tests build their fixtures inline in temporary directories (`@TempDir`); no fixture files are kept in the repository.
- Property tests check idempotence and the absence of surrounding whitespace in `Text.normalize`.

## Test files

- `CliTest`: end-to-end runs of `Cli.run`. Covers R01 (large class), R02 (fan-in without interface), R03 (foreign table, including text blocks and shared schemas), R04 (static singletons), R05 and R06 (plan steps), JSON escaping, Markdown output, byte-identical repeated runs, `--target`, single-file input, ignored directories, the 2,000,000-byte limit, usage errors (exit 2) and `--help`.
- `MaskTest`: comment and literal masking in the three modes, unterminated constructs and escapes.
- `TextTest`: trimming, lower-casing, blank input and null input.
- `TextPropertiesTest`: jqwik properties of `Text.normalize`.
- `AcceptanceLiteralsTest`: the skill frontmatter, the README section headings and the 70-line limit, the existence of the docs files, and that the Lite skill does not reference the private pack.

## Coverage

No coverage tool or threshold is configured in the reviewed code.
