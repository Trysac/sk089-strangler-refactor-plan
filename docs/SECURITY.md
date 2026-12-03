# Security notes

## Threat model

`io.github.trysac:strangler-refactor-plan` reads files and writes text. It never compiles, executes or imports the code it analyses, and it makes no network calls and reads no environment variables.

### Defended

- **Code execution from inputs**: the analysed Java and Markdown are only matched against regular expressions as text.
- **Oversized input**: files over 2,000,000 bytes are skipped with a note on standard error.
- **Unbounded traversal**: directory walks stop at depth 64, read at most 5000 files, and skip `.git`, `target` and `node_modules`.
- **Symbolic links in directory walks**: entries are checked with NOFOLLOW_LINKS, so symbolic links found while walking a directory are not read.
- **Output injection in JSON**: quotes, backslashes and control characters are escaped.
- **Long names in messages**: file names and paths are clipped in error and plan messages.
- **Non-determinism**: output is sorted, so repeated runs on the same input are identical.

### Not defended

- **Markdown injection**: file names and messages are written to the Markdown report without escaping, so a crafted file name can alter the report layout.
- **Symbolic links given as the root path**: a single file argument is read through the link target.
- **Truncation**: beyond 5000 files and the top 20 coupling rows, results are silently omitted.
- **Parsing accuracy**: the scanner is text-based; it can miss or misreport constructs, so findings are not a security audit and do not prove the absence of problems.
- **Supply chain**: the build and test dependencies (JUnit, jqwik) are not audited by this project.

## Publishing

Releases are git tags; publishing to Maven Central needs a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
