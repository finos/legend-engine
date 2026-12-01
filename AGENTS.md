# Agent Build Guidance

## Maven workflow for Pure modules

Pure Maven modules do not support reliable incremental lifecycle builds. After changing
Pure or module sources, rebuild the directly touched module from the repository root with:

```bash
mvn clean install -DskipTests -pl <module-path>
```

The `clean` is required because stale Pure PAR/generated-repository state can cause errors such
as `The code repository ... already exists`.

When no source files have changed and only a test rerun is needed, bypass the Maven lifecycle and
invoke Surefire directly so Pure source compilation, PAR generation, Java code generation, and test
compilation are not repeated:

```bash
mvn -pl <module-path> org.apache.maven.plugins:maven-surefire-plugin:2.22.2:test
```

Direct Surefire runs assume the module was previously clean-installed and its `target/` outputs are
current. Do not use `-am` or rebuild dependents unless explicitly requested.

## EMIT tests

EMIT (Engine Model Integration Tests) runs models written in Legend grammar through parse, compile,
generation, test execution, and plan generation (`docs/emit/emit.md`). A change that such a model
can observe ships with an EMIT model, unless section 1.1 of `docs/emit/emit-authoring.md` says it
needs none; the PR description says which.

The procedures are Claude Code skills, written so that any agent can follow them:

- `.claude/skills/add-emit-tests/SKILL.md`: deciding, placing, writing, and verifying a model.
- `.claude/skills/review-emit-tests/SKILL.md`: checking a change's EMIT coverage in review.

If your agent does not load skills, read these files directly.
