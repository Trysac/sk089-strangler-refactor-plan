# Usage

```sh
strangler seams <path> [--target <package>] [--format json|md] [--max-lines N] [--fan-in N]
```

`<path>` is a `.java` file or a directory. A directory is scanned for `*.java` files (sources) and
`*.md` files whose name contains `plan` (plans; other Markdown is ignored), skipping `.git`,
`target` and `node_modules`, to a depth of 64 and at most 5000 files (extra files are skipped).
A file passed directly is checked as a plan if it is Markdown. Symlinks are not followed. A file over
2000000 bytes is skipped with a warning on stderr. Files are read as UTF-8 text and are never
compiled or executed.

| Flag | Default | Meaning |
|---|---|---|
| `--target <package>` | none | Analyse only classes whose package equals or starts with the value. Other files still count as dependents. |
| `--format json\|md` | `json` | Output format. |
| `--max-lines N` | `1000` | Line limit of rule R01. |
| `--fan-in N` | `10` | Dependents threshold of rule R02. |
| `--help` | | Print usage and exit 0. |

The JSON report has `findings` (rule, file, line, message), `coupling` (type, file, lines, fanIn; the
top 20 by fan-in) and `summary`. The Markdown report has the same data. Output order is stable and
the same input always yields byte-identical output.

## Plan format

Rules R05 and R06 read Markdown plans. A step is a heading of level 2 to 4 that starts with `Step`,
for example `## Step 1: Extract the facade`. Inside the step, a line `Verify: <command>` and a line
`Rollback: <action>` are expected (optional list dash and bold markers allowed). The step ends at the
next heading outside a code fence.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | at least one finding |
| 2 | usage error |
