# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

Toolchain: **JDK 17** (Maven enforcer: `[17,18)`), **Maven 3.6.2+**. Full clean build is expensive (15–25 min); prefer `-T 4` and `-DskipTests` during iteration.

```bash
mvn clean install -DskipTests -pl <module-path>    # directly touched module
mvn checkstyle:check@verify -pl <module-path>      # Checkstyle (blocking in CI)
```

Name the `verify` execution: it carries the project's `checkstyle.xml`, and a bare `checkstyle:check` runs the
plugin's default Sun rules instead, reporting hundreds of violations that mean nothing here.

Always pass `clean` for lifecycle builds — several Pure Maven plugins are buggy and fail with
stale/generated-repository errors (for example, `The code repository ... already exists`) when
building over a prior target directory. Build only directly touched modules; do not use `-am` or
rebuild dependents unless explicitly requested.

**`-am` itself is not forbidden — it's the normal, correct way to resolve a missing dependency
chain in a solo build.** The rule above is about *needless* rebuilding (don't drag in an
already-current dependency tree during fast iteration) and, more importantly: **never run two
`-am` builds concurrently in the same checkout.** `-am` pulls in and rebuilds the *entire* shared
transitive closure, not just what changed — two such builds racing each other reliably corrupt
both, with distinctive signatures in modules *neither* build touched: `cannot find symbol CoreGen`
or similar errors in generated sources (one build's `clean` deleting a shared module's `target/`
while the other's codegen is mid-write into it), `Failed to delete .../target` (clean racing a
still-open file handle), `Cannot analyze dependencies: <jar>` (one build's `dependency-analyze`
reading a jar the other is still writing). If you're coordinating multiple agents/people on one
feature, either give each a separate git worktree, or — if sharing one checkout is unavoidable —
serialize: one named module at a time, without `-am`, never two `-am` invocations overlapping in
wall-clock time. `-Drevision`/`-Dmaven.repo.local` isolation (below) does **not** protect against
this — it isolates where resolved artifacts are cached, not the in-tree `target/` directories a
concurrent `clean` physically deletes.

For a changed Pure/module source, use:

```bash
mvn clean install -DskipTests -pl <module-path>
```

When no source files changed and only tests need to be rerun, bypass the Maven lifecycle and invoke
Surefire directly. This reuses the existing `target/` outputs without repeating Pure PAR generation,
Pure compilation, Java code generation, or test compilation:

```bash
mvn -pl <module-path> org.apache.maven.plugins:maven-surefire-plugin:2.22.2:test
```

The direct test-only command is valid only when the module was previously clean-installed and its
compiled outputs are current. If sources/resources changed, clean-install first.

Invoking Surefire this way, outside the module's own lifecycle binding, skips whatever POM-bound
execution normally supplies the `argLine` property (JVM heap flags, etc.) — without also passing
`-DargLine="-Xmx8g"` (or whatever the module's profile would have set), the forked test JVM
launches with the literal, unexpanded string `${argLine}` and crashes immediately with "The forked
VM terminated without properly saying goodbye." That message gives no hint the real cause is a
missing property substitution, not a real test crash — pass `-DargLine` explicitly whenever you
use this fast path.

### Isolate your build from the shared `~/.m2` cache

All checkouts share one local repository, and every branch builds the same
`<version>-SNAPSHOT` coordinates. If two working copies are built at different times, whichever
installed last wins, and the other silently runs against the wrong jars. This is especially
dangerous for Pure modules, whose `.pure` sources are compiled to bytecode inside the installed
jar — a stale jar produces failures with no connection to anything you changed.

**Stamp the build with `-Drevision`.** The reactor uses Maven CI-friendly versions — a single
`<revision>` property in the root `pom.xml`, which every module inherits — so overriding it on the
command line gives the whole build its own coordinates without editing a single file:

```bash
mvn clean install -DskipTests -Drevision=$(git rev-parse --abbrev-ref HEAD)-SNAPSHOT
mvn clean test -pl <module>  -Drevision=$(git rev-parse --abbrev-ref HEAD)-SNAPSHOT
```

Installs land under those coordinates and cannot collide with another checkout. Pass the same
`-Drevision` on **every** command in the session, tests included — one that omits it silently builds
and resolves the shared `4.x.y-SNAPSHOT` coordinates again. Never commit a changed `<revision>`.

**When you must not write to `~/.m2` at all** — someone else's build is running concurrently, or the
shared repository already holds jars from another branch you do not want to read — add a chained
local repository as well. Maven 3.9+ writes to the **head** and reads through to a read-only
**tail**:

```bash
HEAD=/tmp/m2-$(git rev-parse --abbrev-ref HEAD)
mvn clean install -DskipTests -pl <changed-modules> \
    -Dmaven.repo.local=$HEAD -Dmaven.repo.local.tail=$HOME/.m2/repository
```

Nothing is written to `~/.m2`, and anything you did not build resolves from it as usual, so there is
nothing to re-download and `-o` still works. Naming only the changed modules is enough when the
tail's engine jars match your branch; when they may not, add `-am` so every engine-internal artifact
is built from source and only third-party dependencies come from the tail. Delete `$HEAD` when done.

Do **not** isolate with `versions:set` — it rewrites every `pom.xml` in the reactor, which buries the
real diff and can be committed by accident. `-Drevision` achieves the same thing with no edits.

Symptoms of a collision, when you have skipped isolation altogether: tests failing in modules you
never touched, a test count that changes between identical runs, or a failure that disappears after
rebuilding an unrelated module. Suspect the cache before you suspect your change.

**Isolation and speed are independent — pass both, not just one.** `-Drevision`/worktree isolation
says nothing about how fast the build runs. Pair isolation flags with `-T 4` and, for a large
multi-module chain, real heap headroom via `MAVEN_OPTS` (e.g. `export MAVEN_OPTS="-Xmx24G"` — a
~20-module `-am` chain doing Pure PAR generation has OOM'd at `-Xmx8G` but not at `-Xmx24G` in
practice) rather than editing the tracked `.mvn/jvm.config`. When piping build output through
`| tail` for readability, capture the real exit code separately (`${PIPESTATUS[0]}`) — `tail`'s own
exit status otherwise masks a genuine Maven failure.

**Don't assume `~/.m2/repository` is the local repo path.** Some machines override
`<localRepository>` in `settings.xml`. Check with `mvn help:evaluate
-Dexpression=settings.localRepository` (or read `settings.xml` directly) before concluding an
artifact "has never been built" from an empty-looking directory search.

**A "missing artifact" error can point at the wrong module.** If a `-pl` build reports a missing
artifact that's visibly present on disk in the right local repo, check whether an **ancestor POM**
in the `<parent>` chain (an aggregator `pom`-packaged module, not the leaf module the error names)
was never itself installed under the active `-Drevision`. Each ancestor needs its own one-off
`mvn install -N` (non-recursive) before the leaf module's build will resolve.

**A leaf module's build isn't always cheap.** A module's POM can declare `runtime`-scope
dependencies on far more adapters/dialects than its own tests exercise (the REPL's relational
module, for one, unconditionally depends on every dialect's `-PCT` module, cloud ones included) —
forcing a full `-am` rebuild of modules completely unrelated to your change just to make the leaf
module link. Check a leaf module's POM for `runtime`-scope breadth before assuming its build is
cheap.

**On a long-lived, multi-session feature branch, periodically force a true `clean` rebuild** of
every module you've touched — not just the newly-changed ones. A module resolving an
already-installed jar from an earlier session can silently hide a real, independently-reproducible
compile bug in code nobody re-touched; only a bare (non-`-am`) `clean` recompile of that specific
module surfaces it.

The failure mode isn't limited to hiding a *bug* — it can just as easily hide a *fix*, which is
harder to catch because nothing looks wrong. A Pure module's compiled bytecode and the `.pure`
source resource packaged alongside it in the same jar can genuinely diverge after many builds
under one reused `-Drevision`: the packaged source reflects your latest edit, but the compiled
output doesn't, so a correct change silently behaves as if it were never made — with no error,
just unchanged output. If a change that should visibly affect behavior appears to have no effect
at all, suspect this before suspecting your own logic: compare the compiled artifact's timestamp
against your edit, or grep the compiled output directly for text unique to your change, and
rebuild under a fresh `-Drevision` if anything's off.

See also `docs/engineering/guides/build-and-ci.md` for general Maven lifecycle, plugins, and CI
pipeline mechanics (it does not currently cover `-Drevision`/`-am`/`-T`/`-Dmaven.repo.local` —
that's this section).

Run the server (main: `org.finos.legend.engine.server.Server`):
```
server legend-engine-config/legend-engine-server/legend-engine-server-http-server/src/test/resources/org/finos/legend/engine/server/test/userTestConfig.json
```
Swagger: <http://127.0.0.1:6300/api/swagger>.

Pure IDE (main: `org.finos.legend.engine.ide.PureIDELight`) — required for iterating on `.pure` code without rebuilding Java. Args: `server legend-engine-core/legend-engine-core-pure/legend-engine-pure-ide/legend-engine-pure-ide-light-http-server/src/main/resources/ideLightConfig.json`. UI at <http://127.0.0.1:9010/ide> — read the port from `ideLightConfig.json` rather than assuming it.

The IDE's delta compiler is drivable over HTTP (`POST /executeGo`), which turns a `.pure` edit-test cycle into seconds instead of a 15–25 min rebuild. **`openFiles` in that payload overwrites the target file on disk**, so every submission must be a delta of the existing version: `GET /fileAsJson/<path>` to read the current content in full, apply the edit to that text, submit the whole result. Never compose the file from scratch — anything you omit is silently deleted, and `welcome.pure` is gitignored so git cannot recover it. See `docs/engineering/guides/pure-ide-delta-compiler-debugging.md`.

IntelliJ gotcha: **disable** `Clear output directory on rebuild` under `Preferences → Build → Compiler`. It wipes generated Pure-runtime resources the server needs to start, producing `ClassNotFoundException` for generated classes.

### Claude Code dev-loop plugin (`pure-dev`)

This repo ships a Claude Code plugin (`.claude-plugin/marketplace.json` + `plugins/pure-dev/`) that
wraps the Pure LSP into a warm, incrementally-compiling daemon — the same fast edit-test loop as the
delta compiler above, but driven through skills instead of hand-built HTTP calls against
`ideLightConfig.json`'s server. **Not installed by default** — enable it once per machine:

```bash
bash .claude-plugin/install-pure-dev
```

Then restart the agent. Once installed, prefer these skills over `mvn clean install` or the raw
`/executeGo` HTTP calls above when iterating on `.pure` code: `pure-lsp-check` (compile-check a file
in ~1s), `pure-lsp-go`/`pure-lsp-execute`/`pure-lsp-execute-parallel` (run `go()`, a specific
function, or whole test scopes), `pure-lsp-launch-engine` (the one-command way to start the daemon
scoped to this repo, backend engine Server included), and `pure-chain-update` (resyncing a local
legend-pure + legend-engine checkout). Deep internals and operating rules live in
`plugins/pure-dev/references/lsp-devloop-internals.md` and `lsp-devloop-usage-rules.md`.

### Claude Code review plugin (`engine-review`)

`plugins/engine-review/` reviews a change for impact in the hot areas: SQL generation, protocol JSON,
and auth/JDBC connectivity. It builds base and head, runs the EMIT corpus on both with
`legend.emit.snapshot.dir` set (`docs/emit/emit.md` §5.5), and reports how the generated SQL, the
plans and the PMCD JSON changed. Install it with `bash .claude-plugin/install-engine-review`, then use
the `review-impact` skill. The first run on a base commit costs one closure build of about 15 min,
cached under `~/.cache/legend-engine-review`.

## Tests

JUnit 5 for new tests (JUnit 4 exists but is legacy — don't add more). Typical patterns:
```bash
mvn test -pl <module-path> -Dtest=TestClassName
mvn test -pl <module-path> -Dtest="TestClassName#testMethodName"
mvn verify -Pintegration-test                # Docker-based (Testcontainers)
```

Class naming: `Test<Subject>` (preferred) or `<Subject>Test` (legacy), `Test<Subject>WithH2` for H2-backed integration, `PCT<Store>_<Dialect>_Test` for PCT variants.

### SQL assertions in relational Pure tests

Assert generated SQL text only through the family in `meta::relational::functions::asserts`
(`core_relational/relational/tests/testAssert.pure`): `assertSameSQL`, `assertSameSQLs`,
`assertSQLContains`, `assertSQLDoesNotContain`, `assertSQLStartsWith`, `assertSQLMatches`.
Never use a bare `assertEquals`, `->contains(...)` or `->startsWith(...)` on a SQL string: the family is the
single place that honours `SqlAssertMode` (compiled runs: `-Dpure.options.SqlAssertModeSkip=true` or
`-Dpure.options.SqlAssertModeLog=true`), which lets other flows (TDS v2 comparison, optimizer sweeps) switch SQL
comparison off without editing tests, and a guard test (`assertNoSqlAssertBypasses`, one per dialect module that has a
test runner) fails on bypasses. Assert result rows alongside the SQL wherever the test can execute the query.

### PCT (Pure Compatibility Tests)

PCT is how cross-store behavioural parity is enforced. Pure functions marked `<<PCT.test>>` run against every registered store, in one of three categories:

- **Default-profile** (run on every PR, no setup needed): H2, DuckDB, Java binding.
- **Cloud** (`pct-cloud-test` Maven profile, requires account secrets — genuinely unrunnable
  locally; in CI the cloud suites run only on the daily scheduled build, and release builds enable
  the profile at build time only, to generate those adapters' PCT reports): Postgres, Snowflake,
  BigQuery, Databricks, Spanner, MemSQL.
- **Testcontainers-based** (no special Maven profile, no cloud credentials — needs a working
  Docker/Podman daemon, which may well be available locally even when it looks like a
  credential-gated dialect at a glance): Oracle, SQL Server confirmed so far — check a
  dialect's own `-PCT` module for a `*TestConnectionIntegration`/`*PCTContainer` class before
  assuming it needs secrets you don't have.

Run a single dialect's PCT suite:
```bash
mvn test -pl legend-engine-xts-relationalStore/legend-engine-xt-relationalStore-dbExtension/legend-engine-xt-relationalStore-h2/legend-engine-xt-relationalStore-h2-PCT
```

When a PCT test fails on a target, decide: real bug → fix; legitimately unsupported → add the test to that adapter's JSON manifest file under `src/main/resources/<repo-name>/` (directly inside the adapter's Pure repository directory, so it's visible from the Pure IDE; repositories hosting several adapters keep a `<adapter>/` subdirectory per adapter) as an `exclusions` entry with the `test` FQN and `expectedError` string (the test runner prints the copy-paste snippet on failure). See `docs/pct/expected-failures-howto.md`.

Detailed PCT authoring guides: `docs/pct/` (`purefunction-howto.md`, `native-howto.md`, `wiring-howto.md`, `conventions.md`). PCT framework itself is defined in `legend-pure` upstream.

### EMIT (Engine Model Integration Tests)

EMIT runs models written in Legend grammar through parse, compile, generation, test execution, and plan generation (`docs/emit/emit.md`). A change that such a model can observe ships with an EMIT model, unless `docs/emit/emit-authoring.md` §1.1 says it needs none; the PR description says which. The `add-emit-tests` skill (`.claude/skills/`) covers deciding, placing, writing, and verifying one; reviewers check the same with `review-emit-tests`.

## Architecture

Legend Engine is the execution backbone of the FINOS Legend platform: a Dropwizard HTTP server wrapping a Pure language runtime. Given a Pure query + Mapping + Runtime, it executes the five-stage pipeline:

1. **Grammar ↔ Protocol** — `POST /api/pure/v1/grammar/transformGrammarToJson` — ANTLR4 parsers ↔ `PureModelContextData` POJOs.
2. **Compilation** — `POST /api/pure/v1/compilation/compile` — builds a fully-typed `PureModel` (in-memory Pure graph) via multi-pass compiler.
3. **Plan generation** — `POST /api/pure/v1/executionPlan/generate` — `PlanGenerator` calls into Pure; `meta::pure::router::routeFunction` dispatches sub-expressions to `StoreContract`s; produces an `ExecutionPlan` tree; `PlanTransformer`s (e.g. `JavaPlatformBinder`) add platform-native nodes.
4. **Plan execution** — `POST /api/pure/v1/execution/execute` — `PlanExecutor` walks the tree; each node type goes to a registered `StoreExecutor`; results streamed as `Result`/`StreamingResult`.
5. **Service execution** — compiles + plans + executes a packaged Legend Service inline.

Production always runs **compiled mode** (Pure functions pre-translated to Java bytecode at build time — see `legend-engine-pure-runtime-java-extension-compiled-*`). The Pure IDE path uses interpreted mode.

### Module taxonomy (prefix-based)

| Prefix | Role |
|--------|------|
| `legend-engine-core` | Compiler, grammar, plan generation, plan execution, Pure runtime wiring |
| `legend-engine-xts-*` | Extension modules — stores, formats, DSLs, function activators |
| `legend-engine-config` | Server assembly, REPL, configuration |
| `legend-engine-application-query` | Saved-query backend |

Dependency direction: `config → xts-* → core → legend-pure → legend-shared`. Extensions depend only on core interfaces (one common exception: several `xts-*` modules reuse `xts-relationalStore` for their relational test harness).

Sub-module suffixes are consistent across `xts-*`: `-grammar`, `-protocol`, `-compiler`, `-pure`, `-execution`, `-http-api`. Use this convention when adding a new extension.

### Extension architecture — how to add stores/formats/DSLs

Two parallel SPI mechanisms, both required for a full extension:

- **Java side:** register SPI implementations via `java.util.ServiceLoader` (files under `META-INF/services/`): `CompilerExtension`, `StoreExecutorBuilder`, `PlanGeneratorExtension`, `PureGrammarParserExtension`.
- **Pure side:** register against `meta::pure::extension::Extension` — aggregates `availableStores` (StoreContracts), `availableExternalFormats`, `availableFeatures`, `availablePlatformBindings`. The `Extension` is threaded through all planning/execution functions as an explicit parameter.

When adding a new store, also register a `-PCT` module and add it to `.github/workflows/resources/modulesToTest.json` in the appropriate CI group.

### Key data structures

- `PureModelContextData` — JSON-serialisable model snapshot (protocol POJOs).
- `PureModel` — compiled in-memory Pure graph (wraps legend-pure's `ModelRepository`).
- `ExecutionPlan` (Pure) / `SingleExecutionPlan` (Java POJO) — tree of `ExecutionNode`s.
- `ExecutionState` — mutable bag threaded through the executor (variables, result caches).
- `Extension` (Pure) — registry of all active plug-ins; must be passed into most planning/execution calls.

### Protocol versioning

Protocol classes are versioned (`v1_24_0`, `v1_25_0`, …). Breaking changes require a new version sub-package, a transfer function from the old version, and an entry in `PureClientVersions`. Do **not** mutate an existing version's classes.

## Conventions to follow

- **Indentation:** Java 4 spaces, Pure 2 spaces, XML/JSON/YAML 4 spaces. No tabs anywhere (`.java`, `.xml`, `.pure` all checked).
- **Braces:** always required (including single-statement `if`). Opening brace on a new line; closing brace alone on its line.
- **Copyright header:** every new file (including `.pure`) needs the Apache 2.0 header — Checkstyle enforces this.
- **Logging:** SLF4J only — never `System.out.println`. For `INFO`-level operational events use `LogInfo` wrapper + `LoggingEventType` enum (in `legend-shared`); add new event types to the enum rather than free-text strings. Never log credentials/tokens, not even at DEBUG.
- **Errors:** user-facing errors throw `EngineException` with `SourceInformation` and an `EngineErrorType` (`COMPILATION`/`EXECUTION`/`PARSER`/`INTERNAL`). Don't swallow exceptions. Pure-level: `assert(cond, | 'msg')` or `fail('msg')` — the Java layer converts `PureException` → `EngineException`.
- **Comments:** naming is the documentation. A function name and its body should read better than any
  comment you could put above them; if they don't, rename or restructure rather than explain. Do not
  narrate what the code does, and do not rationalise why you wrote it — both restate the code and
  both go stale the moment it changes.

  A comment earns its place only when the code is *genuinely ambiguous*, or when it looks like it
  contradicts the status quo and a reader would otherwise "fix" it: a spec or dialect quirk being
  worked around, a deliberate deviation from the surrounding pattern, an ordering constraint that
  isn't visible locally, or a link to an issue. Write the surprise, not the summary.

  **Tests are not an exception, they are the clearest case.** A test's name and its assertions
  already state the intended behaviour; a comment above them almost always repeats it. Name the test
  so the comment becomes unnecessary. The only test comment worth keeping is one explaining why an
  assertion that *looks* wrong is correct.

  Match the surrounding file's comment density; most functions here have none.
- **Grammar changes:** update both parser and composer, and add a round-trip test.
- **Tests:** use `JsonUnit.assertJsonEquals` for JSON comparison (not `String.equals`). Pure test resources go under `src/test/resources/` mirroring the production package.

## Further docs in this repo

- `docs/engineering/README.md` — full engineering documentation index (architecture deep-dives, module reference, guides).
- `docs/engineering/architecture/` — overview, domain concepts, key Java/Pure areas, execution plans, router/Pure-to-SQL, pre-evaluation, Alloy compiler.
- `docs/engineering/standards/coding-standards.md` — Checkstyle rules, naming, PR checklist.
- `docs/engineering/testing/testing-strategy.md` — test pyramid, frameworks, PCT, CI matrix.
- `docs/pct/` — PCT framework how-tos (Pure functions, native functions, wiring, expected failures, conventions, taxonomy).
- `docs/emit/` — EMIT design (`emit.md`, including the feature taxonomy) and authoring guide (`emit-authoring.md`).
