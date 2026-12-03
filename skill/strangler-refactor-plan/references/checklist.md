# Step checklist

- The step changes one thing and can be reviewed alone.
- It has a `Verify:` line with a command that fails when the step is wrong.
- It has a `Rollback:` line that restores the previous state.
- Characterization tests exist before behaviour moves.
- The routing switch defaults to the old path until the comparison is clean.
- Singletons and static access on the path are replaced by injected dependencies first.
