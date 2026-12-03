# Text-based coupling analysis with masked sources

Status: accepted (generated, pending human review)

## Context

The strangler CLI must rank coupling of Java sources and check refactor plans without compiling code, without network access or environment reads, and with byte-identical output across runs.

## Decision

Java sources are analysed as text. Comments and string literals are blanked (or kept alone for SQL detection) by a small state machine that preserves offsets and line breaks. Rules R01 to R04 then use bounded regular expressions on the masked text. Plans are Markdown with step headings, read line by line (R05, R06). Findings are sorted by file, line and rule. Input size, file count and walk depth are capped, and failures use one typed error with a stable code. There is no dependency beyond the JDK.

## Consequences

The analysis is fast, deterministic and works on code that does not compile. It is heuristic: dependents are counted by word match and the module of a class is inferred from its package, so false positives and negatives are possible, and the docs state this per rule. Files above 2 MB or more than 5000 files are rejected instead of being analysed partially.
