# Rules

All rules are text heuristics: code is never compiled or executed, and comments and string literals
are blanked before structural matching.

## SK089-R01

**What:** a type declared in a file with more lines than `--max-lines` (default 1000).
**Why:** a giant class concentrates change and is the usual target of a strangler plan.
**Fix:** pick a seam, extract a facade or interface and move behaviour in small steps.
**Caveat:** the whole file is counted, including blank lines and comments.

## SK089-R02

**What:** a `class` with at least `--fan-in` other files that mention its name and with no `implements` clause.
**Why:** many dependents on a concrete class make substitution hard.
**Fix:** introduce an interface and migrate callers one by one.
**Caveat:** dependents are counted by word match, so a common class name can overcount.

## SK089-R03

**What:** a string literal with `FROM`, `JOIN`, `INTO` or `UPDATE` followed by `schema.table` where the schema differs from the last segment of the file's package (`dbo` and `public` are ignored).
**Why:** reading another module's table couples modules through the database.
**Fix:** call the owning module through an API or a view it publishes.
**Caveat:** the module is inferred from the package name only; SQL built from concatenated literals is not seen.

## SK089-R04

**What:** a static singleton: `static T getInstance(`, `static final T INSTANCE =` or `private static T instance`.
**Why:** global state blocks substitution behind a seam.
**Fix:** inject the dependency through a constructor or an interface.
**Caveat:** any `static final ... INSTANCE =` constant matches, even if it is not a singleton.

## SK089-R05

**What:** a plan step (`## Step ...`) with no `Verify: <command>` line.
**Why:** a step that cannot be verified cannot be merged safely.
**Fix:** add the command that proves the step, for example `Verify: mvn test`.
**Caveat:** the command text is not executed or validated; it only has to be non-empty.

## SK089-R06

**What:** a plan step with no `Rollback: <action>` line.
**Why:** every step needs a point of return.
**Fix:** add the action that undoes the step, for example `Rollback: flip the routing switch off`.
**Caveat:** only a non-empty line is required; its quality is not judged.
