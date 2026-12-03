# Project record

## Objective

Help teams with legacy Java code refactor a large module in small, verifiable steps using the strangler pattern. The CLI measures coupling in Java sources and checks that each step of a Markdown plan has a verification command and a rollback point.

## Scope

- In scope: the `strangler seams` command with rules SK089-R01 to SK089-R06, the `--format json|md` output, and the free Lite agent skill under `skill/`.
- Out of scope: executing the refactor, changing code, deciding the target architecture, compiling or running the analysed code, and any network or environment access.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Values not yet measured are marked pending measurement.

| Metric | Value |
|---|---|
| Tokens (input / output) | 636727 / 214580 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.3766 |

## Factory run sk089 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4559 | 128000 | 0 | 8412 | 0.6450 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4559 | 62091 | 0 | 8412 | 0.3154 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 8 | 1330 | 9133 | 62626 | 0.0424 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 14 | 5093 | 32895 | 173493 | 0.1505 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 20 | 7391 | 26803 | 263171 | 0.1673 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 10 | 1554 | 9864 | 81525 | 0.0484 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 29918 | 9121 | 0 | 0 | 0.0076 |

Total: $1.3766. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
