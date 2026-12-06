---
name: strangler-refactor-plan
description: "Break a large legacy refactor into small verifiable steps using the strangler pattern: seams, facades, parallel runs and rollback points. Reads Java sources to rank coupling. Use when planning a large legacy refactor or splitting a giant class."
metadata:
  version: "1.0.0"
---

# Strangler refactor plan (Lite)

## When to use

- The user asks to plan the refactor of a module, mentions the strangler pattern or asks to split a giant class.
- A class has thousands of lines or many incoming dependencies.
- A gradual migration to another layer or service is needed.

Only use it on the user's own code. It plans; it never changes code or picks the target architecture.

## When NOT to use

- Code without tests: pin behaviour first with characterization-tests.
- Non-Java codebases: the coupling ranking reads Java sources.
- Framework upgrades with a known path: use spring-boot-2to3-migration or java21-modernize.
- Small local refactors: the strangler plan pays off on large rewrites, not single methods.
- Executing the refactor: the skill plans steps and rollback points; it does not rewrite code.

## Agent flow

1. Define the goal and the module.
2. Measure size: run `sh scripts/r01.sh <files.java>` (rule R01, large class).
3. Choose the seam (an interface or a facade) for the biggest class.
4. Write characterization tests before moving code.
5. Split the work into steps, each with a `Verify:` command and a `Rollback:` action. Use `references/plan-template.md`.
6. Define the routing switch and a parallel run.
7. Deliver the plan.

## Scripts

`sh scripts/r01.sh [-l limit] file.java...` prints `file:line: SK089-R01 message` for each file with more lines than the limit (default 1000). Exit 0 without findings, 1 with findings, 2 on a usage error. It needs only `awk`.

## References

- `references/plan-template.md`: plan template.
- `references/checklist.md`: checklist for each step.
