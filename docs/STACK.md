# Stack

## Used

| Tool | Why |
|---|---|
| Java 21 | Declared Java release; records, switch expressions and `Stream.toList()` are used. |
| Maven | Build and test runner (`mvn -q package`, `mvn test`). |
| Java standard library | Files, paths, regular expressions and streams; the main code has no other imports. |
| JUnit 5 (Jupiter, params) | Example-based and parameterized tests. |
| jqwik | Property-based tests of `Text.normalize`. |

## Discarded

| Tool | Why not |
|---|---|
| Java compiler or AST parser | The analyzer scans text, so it works on code that does not compile and never runs the code it reads. |
| Network or environment access | Not needed by the analysis; the design avoids both. |
