# Adding a New Relational/SQL Feature (e.g. `Pivot`, Window Functions, CTEs)

This guide covers what's needed to add a SQL-targeted Pure feature — a pivot, a window
frame, a `QUALIFY` clause, a common table expression — turning a Pure expression into SQL
text that's correct across N databases.

**Prerequisite:** `Relation<T>` type inference relies on `legend-pure`; a new operator may
need changes there too — see that project's own guide (linked at the bottom).

**TDS v1 vs. `Relation<T>` (TDS v2):** this guide's running example, `pivot()`, is a native
`Relation<T>` operator — §2 and §3 are written for that shape. A feature on the older
`meta::pure::tds::TabularDataSet` flow (`groupBy`, `restrict`, etc.) shares §4–§5 (both
flows dispatch through the same `getSupportedFunctions()` table into the same
`SelectSQLQuery` AST) but skips most of §2–§3: TDS v1 functions are ordinary, non-native
Pure functions with a fixed return type and no PCT coverage (legacy unit tests only) — though
a lambda-taking TDS v1 function (e.g. `olapGroupBy`) can still need `ParametersInference`
work in `Handlers.java` for its parameter types, even with no return-type work. See
[TDS and Relation](../reference/tds-and-relation.md) if you're in this case.

---

## High-level flow

1. **Find or add the Pure function** — signature, package, module (§1).
2. **Compiler changes** — make it callable and type-check (§2).
3. **PCT** — prove it's correct in-memory before any database is involved (§3).
4. **Pure-to-SQL pushdown** — translate it into the `SelectSQLQuery` AST (§4).
5. **SQL text generation, per dialect** — H2 and DuckDB first, then roll out further;
   record expected failures for dialects that won't support it (§5).

Steps 1–3 are a complete, mergeable PR on their own — the feature works, just always
in-memory. Steps 4–5 are the pushdown optimization and can land as follow-ups (§7).

**Fast iteration:** the `pure-dev` plugin's warm-daemon skills (see
[CLAUDE.md § Claude Code dev-loop plugin](../../../CLAUDE.md)) cover every `.pure`-side edit
across steps 1–5; this guide points to the specific skill at each step. `Handlers.java` is
Java, not Pure, and still needs a normal module rebuild.

---

## 1. Find or add the Pure function

Decide what you're building first — it determines how much of this guide applies:

| Your feature is... | New syntax (§2.1)? | Return-type inference (§2.2)? | PCT (§3)? | `pureToSqlQuery` (§4)? |
|---|---|---|---|---|
| A new `Relation<T>` native operator, e.g. `pivot()` | Rare | Yes, custom `ReturnInference` | Yes | Yes |
| A new `TabularDataSet` (TDS v1) function | Rare | No — ordinary Pure type inference | No (legacy unit tests only) | Yes, if not already wired |
| A clause legend-pure already modeled as a `SelectSQLQuery` field (e.g. `qualifyOperation`) | No | N/A | N/A | Yes |
| A new SQL dialect, not a new feature | No | No | Run existing suite | No |

`pivot()` is the first row and the running example throughout.

### 1.1 Dataset operator vs. scalar function

Independently of the axis above: a **dataset/shape operator** acts on a whole
`Relation<T>`/`TabularDataSet` and changes its row/column shape (`pivot`, `groupBy`,
`extend`); a **scalar/row-level function** acts inside a row/column expression and returns a
scalar (`length`, `toUpper`, `+`). This is a strong default, not an iron law, but it
determines the easy case at every layer:

| | Dataset operator | Scalar function |
|---|---|---|
| Compiler (§2.2) | Usually a dedicated `ReturnInference` class | Usually a one-line `ps -> res("Type", "mult")` |
| `pureToSqlQuery` (§4.3) | A dedicated processor builds a new AST shape | Routed through `processDynaFunction` — a name→template table |
| `DbExtension` hook (§5.1) | Override `selectSQLQueryProcessor` or a narrower structural hook | One entry in the dialect's `dynaFuncDispatch` map |
| SDT (§5.4) | A new `NodeProcessor`/node type | Fits `SqlFunction`/`sqlFunctionRegistry()` directly |
| PCT shape (§1.2/§3) | Fixture in, reshaped fixture out — assert on *shape* | Embed in `extend`/`filter`, assert on computed *value* |

Exceptions exist at every layer (`filter` is a dataset operator with no custom
`ReturnInference`, since it never changes column shape) — check a close existing function's
actual registration before assuming either path. If your dataset operator is really "a join
with different matching semantics" (as `asOfJoin` was), also check whether it can extend the
existing join/`JoinTreeNode` machinery before assuming you need a brand-new metamodel
subclass (§4.1).

### 1.2 Write down input/output examples before you write any code

Write concrete input → output examples for the exact feature shape before touching grammar,
compiler, or pushdown: the fixture in, the fixture (or scalar value) expected back. For
`pivot()` that's the shape in `transformation/pivot.pure` — a `#TDS ...#` in, a reshaped
`#TDS ...#` out.

Do this now — these examples become the `<<PCT.test>>` assertions (§3), the SQL-generation
golden-test fixtures (§3/§5.3), and (per the legend-pure guide) the dual Java-engine test
cases upstream. Writing them first also surfaces null-handling, empty-input, and multiplicity
edge cases before you've committed to a signature or AST shape that doesn't cover them.

**Validate the SQL side against raw H2 and DuckDB first.** Run the literal SQL text you
expect the feature to eventually generate directly against a plain H2/DuckDB instance (no
Legend involved) and confirm it returns the shape your example claims. This catches a
wrong-by-hand expectation and a false assumption that the dialect supports the construct
natively, before any design work — if the raw SQL doesn't run, you already know that dialect
needs §5.2's rejection guard, not §5.1's native renderer.

### 1.3 New grammar syntax

Most new `Relation` operators need **zero** grammar changes — `->pivot(...)` parses as an
ordinary function call. Check whether your feature genuinely needs new concrete syntax
before touching ANTLR (pivot's own grammar change was for an unrelated cast-type syntax, not
the function call itself).

If you do need grammar changes, follow
[Contributor Workflow § Adding a New Grammar Section](contributor-workflow.md#1-adding-a-new-grammar-section).
Per `CLAUDE.md` § Conventions: update both the parser and the composer, and add a
round-trip test (parse → recompose → assert identical text).

---

## 2. Compiler changes

### 2.1 Alloy compiler vs. Pure compiler

Two different compilers: the Pure compiler (`legend-pure`, compiles the standard library once
at build time) and the Alloy compiler (`legend-engine-language-pure-compiler`, compiles a
`PureModelContextData` snapshot at request time). See
[Alloy Compiler](../architecture/alloy-compiler.md) for the full picture.

- **A plain (non-native) Pure function with a body:** no `Handlers.java` registration needed
  — ordinary Pure type inference handles it.
- **A native function** (e.g. `pivot()`): both compilers need work. The Pure compiler needs
  the native implementation shipped from legend-pure first (the prerequisite); the Alloy
  compiler separately needs its own `Handlers.java` registration to type-check calls without
  re-deriving legend-pure's full unification at request time.

### 2.2 Type inference for native functions

Register a parameter-matching + return-type inference rule in `Handlers.java`. The simple
case is a fixed return type:

```java
register("meta::pure::functions::math::cosh_Number_1__Float_1_", "cosh", true, ps -> res("Float", "one"));
```

`pivot()` needed more, since its column set isn't known until runtime:

```java
h("meta::pure::functions::relation::pivot_Relation_1__ColSpecArray_1__AggColSpec_1__Relation_1_",
  true, ps -> PivotReturnInference(ps, this.pureModel), ps -> true),
```

If your function's overload resolution needs disambiguation beyond arity, add a matcher
predicate instead of `ps -> true` (compare `isEmpty`/`contains`'s dispatch elsewhere in
`Handlers.java`). Literal class-instance arguments (`ColSpecArray`, `AggColSpecArray`, etc.)
are parsed separately in `ValueSpecificationBuilder.java`.

**Don't forget `handlers_dispatch_functions.txt`** (same module) — every `h(...)`/
`register(...)` call needs its exact full Pure signature string added here too,
alphabetically, or `TestHandlersValidation` fails the build immediately.

**Test:** `TestCompilationFromGrammar` — a case compiling a lambda that calls the new
function, asserting it type-checks and infers the expected return type.

**Before writing the inference, check whether you need one at all** — see
[Native Function How-To § Type Inference for Relation Functions](../../pct/native-howto.md#type-inference-for-relation-functions)
for the decision framework and two easy-to-miss consequences for literal-value-dependent
return types: the interpreted engine needs to reconstruct its own return type at runtime, and
every PCT/composition test still needs an explicit `->cast(...)` regardless of real-caller
precision (see [Alloy Compiler § 13](../architecture/alloy-compiler.md#13-common-pitfalls)).

---

## 3. PCT — prove it in memory first

Turn the input/output examples from §1.2 into `<<PCT.test>>` Pure functions and confirm they
pass against the Java/interpreted in-memory engines before touching SQL pushdown at all —
`pure-lsp-execute-parallel --pct-adapter <adapter>` against a warm daemon for the fast loop,
then the real Maven run to confirm.

Running the suite against relational-store PCT modules at this stage will show
pushdown-not-implemented-yet failures — expected; §4–§5 fix them. Classify each per
[expected-failures-howto.md § Classifying an exclusion](../../pct/expected-failures-howto.md#classifying-an-exclusion):

| `expectedError` shape | Means | Action |
|---|---|---|
| `[unsupported-api] ... is not supported yet` | Not wired for this dialect | Record as `needsImplementation` |
| A `java.sql.SQLException` or dialect parse error | The database genuinely can't do this | Record as `unsupportedFeature` |
| `expected: X actual: Y` | **Wrong SQL that runs and returns bad data** | Never record — fix it |

Record exclusions in `src/main/resources/pct-manifests/<adapter>/<Category>Functions_manifest.json`
— the failing test run prints the exact JSON snippet to paste in. A `needsImplementation`
classification needs a companion SQL-generation golden test asserting the current (wrong)
SQL with a comment naming the defect — see
[expected-failures-howto.md § Evidence rule](../../pct/expected-failures-howto.md#evidence-rule).

**`pivot()`'s own rollout is not a complete reference for SDT coverage** — it has a dedicated
SDT node (`PivotedRelation`) with no implemented `NodeProcessor` anywhere, so every `pivot`
PCT test is excluded on H2. That's an accepted, known gap in this guide's own example, not a
pattern to repeat — see §4.4 for when SDT coverage is required scope.

**Sizing note:** see `CLAUDE.md` § PCT for which dialects need CI cloud credentials vs. a
local Testcontainers/Docker run vs. nothing extra at all. A new test family typically needs
exclusion entries across roughly a dozen manifests — stage new test families one axis at a
time rather than landing full cross-dialect support in one PR.

Add composition tests now, not later — how the operator behaves chained with `filter`,
`extend`, `groupBy`, etc. `.../relation/tests/composition.pure` is where these go; real bugs
in `pivot()`'s history were found here, not in single-operator tests.

---

## 4. Pure-to-SQL pushdown

If your operator already works in-memory, it already executes against relational-store data
— Pure just fetches rows and applies it client-side. This step teaches `pureToSqlQuery` to
translate it into the `SelectSQLQuery` AST so the database does the work instead.

### 4.1 Where the AST shape lives: legend-pure or legend-engine

**Check for an existing reusable extension point first.** A specialization of an
already-named type can often be declared entirely in legend-engine, piggybacking on a
parent field legend-pure already exposes — `StaticPivot extends
meta::relational::metamodel::Pivot` reuses `SelectSQLQuery.pivot` this way, with zero
legend-pure change. This is only safe for a genuine semantic specialization of the parent —
subclassing a same-shaped-but-different sibling purely to reuse its field makes the new type
silently match every `match([...])`/`instanceOf` dispatch written for the real parent across
every dialect file.

Failing that, legend-pure usually needs to carry the new AST shape already (the "Pattern B"
metamodel work from the legend-pure guide) — for `pivot()` that's the `Pivot` class plus
`SelectSQLQuery.pivot : Pivot[0..1]`, added upstream in `relational.pure`. But not every new
node needs legend-pure: recursive CTE's `RecursiveCommonTableExpression` lives entirely in
legend-engine's own `pureToSQLQuery/metamodel.pure`, because the shape is specific to how
*this repo's* pushdown pipeline represents a CTE, not a cross-cutting concept legend-pure's
metamodel needs to know about. The test: does the shape describe something legend-pure's own
native function/metamodel already reasons about (→ legend-pure), or is it purely an artifact
of how `pureToSqlQuery` builds SQL (→ legend-engine)?

**The legacy pipeline's metamodel is not shared with SDT** — see §4.4.

### 4.2 Router routing registries

`meta::relational::contract::supports(f, state)` (in `storeContract.pure`) is the registry
that decides whether a function can push down — it feeds the `getSupportedFunctions()`
dispatch table §4.3 extends. `StoreContract.shouldStopRouting` is a narrower, separate list
of already-concrete relational primitives where routing must stop recursing; you'll rarely
touch it. See [Router & Pure-to-SQL](../architecture/router-and-pure-to-sql.md) for the full
pipeline.

If your operator's lambda argument binds its own nested relation (a step function, a join
predicate), check clustering too — `router_routing.pure`'s `shouldStopFunctions` and
`router/store/cluster.pure`/`routing.pure`. Most features never touch this; it only matters
when the lambda argument itself contains a store-routable sub-expression.

### 4.3 Implement the processor

Add a `supportedFunctions` dispatch entry in
`legend-engine-xt-relationalStore-core-pure/.../pureToSQLQuery/pureToSQLQuery.pure` so
`processValueSpecification` recognizes your function and builds the right AST node — pivot's
entry points at `processPivot`. See
[Router & Pure-to-SQL § 4.4](../architecture/router-and-pure-to-sql.md#44-how-tosqlquery-works)
for the dispatch mechanics.

A top-level `let` in your feature's test expressions is handled automatically as a CTE via
`processFunctionDefinition` — don't special-case it (see
[Router & Pure-to-SQL § 4.4.1](../architecture/router-and-pure-to-sql.md#441-multi-statement-bodies-and-cte-generation)).
A CTE *variant* (recursive, materialized) is not automatically free, though — treat it as new
AST work like anything else in this section.

If your feature is pushdown-only (already modeled as a `SelectSQLQuery` field in legend-pure,
no standalone Pure function trigger), this is the step where you wire the Pure-level
construct that produces it into the dispatch table.

### 4.4 The SQL Dialect Translation (SDT) pipeline

A genuinely separate pipeline — not a variant of §4.1–4.3. SDT converts into its own
Postgres-flavored AST (`toPostgresModel.pure`) and dispatches through dialect-specific
`NodeProcessor`s instead of `DbExtension` hooks. See
[SQL Dialect Translation](../architecture/sql-dialect-translation.md) for the full model;
[§9](../architecture/sql-dialect-translation.md#9-extension-wiring-and-routing) covers
exactly which execution paths route through SDT vs. the legacy framework.

**The short version, since it's easy to get wrong:** H2's *mapped* execution (via a
`Mapping`/`Store`/`Class`) always uses SDT, never the legacy framework — a correct legacy-only
default will compile, pass review, and never run on H2. But that gate doesn't cover calling
your function directly (`rel->myFunction(...)`, no `Mapping` involved — how most PCT tests
and ad-hoc usage call it): that path always routes through SDT for **every** dialect that
registers an SDT extension, not just H2. A legacy-only implementation can compile, pass PCT
on a non-H2 dialect, and still be completely unreachable there — discovered the hard way
building `unpivot()`'s native rendering. Treat "SDT default wired for every dialect the
feature should work on" as required scope for a new Relation function, not an H2-only line
item (§9).

---

## 5. SQL text generation — per dialect, H2 and DuckDB first

Two independent frameworks generate SQL text — know which one a given dialect uses before
touching it (full comparison:
[SQL Dialect Translation § 1](../architecture/sql-dialect-translation.md#1-overview)):

| | Legacy `DbExtension` | SQL Dialect Translation (SDT) |
|---|---|---|
| Carries production traffic for | Every dialect except H2's mapped-execution path | H2 only, today |
| Where you add the feature | `<dialect>Extension.pure` | A `NodeProcessor` + `SqlFunction` in the dialect's `SqlDialect` |
| Default behavior for an unhandled feature | **Silent, possibly wrong SQL** unless guarded | A missing entry is a **hard, named error** |

Most dialects are still on the legacy framework, so this section leads with that; §5.4
covers SDT. **Start with H2 and DuckDB** — the two default-profile dialects that run on every
PR (`CLAUDE.md`).

### 5.1 Native support: override the renderer

If a dialect has native syntax for the feature, override the relevant `DbExtension` hook —
pick the narrowest one that covers it (see
[SQL Dialect Translation § 5.3](../architecture/sql-dialect-translation.md#53-the-dbconfig-and-dbextension-classes)
for the full hook list). DuckDB's native `PIVOT` support, for example, overrides
`processSelectSQLQueryForDuckDB` to branch on `$s.pivot->isEmpty()`. If no existing hook
fits, you may need to add one (rare — `asOfJoin`'s native per-dialect rendering needed a new
`joinProcessor` extension point); check for a close analogue before concluding you need one.

**Verify the dialect's actual grammar against a live instance before writing the renderer —
don't trust memory or documentation.** A throwaway JDBC harness against the engine's own
driver jar (already resolved in `~/.m2` for embedded engines like DuckDB/H2) takes minutes
and catches wrong grammar assumptions immediately — e.g. DuckDB has two different native
`UNPIVOT` grammars, and only one accepts an `INCLUDE NULLS` modifier.

**A native construct can silently invalidate an alias the portable version relied on.**
DuckDB's native `UNPIVOT` drops the source relation's own alias from scope the moment it
applies, so a qualified column reference that worked in the portable `UNION ALL`
decomposition is rejected outright in the native one. Don't assume an existing, already-aliased
object your portable default built is directly reusable by a new native renderer.

### 5.2 No native support: fail loudly, not silently

**Every dialect that doesn't implement the feature must say so explicitly** — one line:

```pure
assertEmpty($s.pivot, 'pivot is not supported');
```

A metamodel field with no guard in an unsupporting dialect is a silent-wrong-SQL bug waiting
to happen, not a deferred feature (`CLAUDE.md` § Conventions: don't swallow exceptions).
Grep every `*Extension.pure` under `legend-engine-xt-relationalStore-dbExtension/` for your
new field/class and confirm each one either renders it or explicitly rejects it.

### 5.3 Rolling out to more dialects, then running PCT per target

Native rendering doesn't need to land with the feature itself — ship the rejection guard
(§5.2) everywhere on day one, then add native rendering per dialect as demand allows.

**Before writing a native renderer for a dialect with a correct portable default, check that
dialect's manifest (§3) for an existing exclusion.** Zero entries means the portable version
already passes cleanly — a native-rendering change there is pure regression risk against a
known-good baseline, not an open coverage question.

**Not every non-default-profile dialect needs CI/cloud credentials to test** — see
`CLAUDE.md` § PCT for the Testcontainers-based category (Docker/Podman only, no special
profile or credentials). Check before assuming you can't verify locally.

Loop per dialect: edit the `.pure` extension file, compile-check with `pure-lsp-check`, run
the PCT suite against a warm daemon with `pure-lsp-execute-parallel --pct-adapter <dialect>`,
then confirm with the real Maven run:

```bash
mvn test -pl legend-engine-xts-relationalStore/legend-engine-xt-relationalStore-dbExtension/legend-engine-xt-relationalStore-<dialect>-PCT
```

Remove that dialect's manifest exclusion once it passes, and update the golden test.

**A green PCT suite does not prove your renderer was actually invoked.** A no-op wiring
mistake (wrong hook, wrong framework — see §4.4) and a correct one are indistinguishable by
test results alone, since both produce correct output via different SQL. Before trusting a
pass:

1. **Confirm the artifact is fresh** — a compiled artifact can silently fail to reflect your
   latest edit on a long-running branch (`CLAUDE.md` § Isolate your build). Check the
   compiled output's timestamp, or grep it for text unique to your change.
2. **Get positive confirmation the new path fired** — prefer a direct trace (`ExecDebug`,
   §6) over inferring from pass/fail. Only reach for a deliberate, type-safe break (append
   invalid text to the rendered string, confirm the suite then fails, revert) when no trace
   is available — and redo step 1 on that build too.

### 5.4 SDT-based dialects

Rare today (H2 only carries production traffic here). See
[SQL Dialect Translation § 11](../architecture/sql-dialect-translation.md#11-adding-a-new-function)
for adding a `SqlFunction`, and
[§ Adding a new node type](../architecture/sql-dialect-translation.md#adding-a-new-node-type-not-a-function)
for a new clause shape — including the per-dialect, hand-maintained `NodeProcessor`
registration lists (no single shared registration point; a default declared once still needs
adding to every dialect's own list by hand). Write at least one `<<SDT.test>>` — dialect
agnostic by construction, and tests real executed behavior, not a SQL-string assertion.

Don't expect automatic parity between the two frameworks (§4.4) — implement on both if your
feature needs to work identically everywhere.

---

## 6. Investigating SQL generation failures

A PCT/golden-test failure rarely shows the SQL that was actually generated — reproduce it.

**Finding the generated SQL:** on a warm `pure-lsp` daemon, `pure-lsp-set-option set
ExecDebug` turns on routing trace + per-node SQL during plan-gen/execute, no database
involved — pair with `ShowLocalPlan` for the full bound plan tree. Write a `go()` calling
your feature and run it via `pure-lsp-go`. In the Pure IDE (no LSP daemon), use
`meta::pure::router::routeFunction(..., ^DebugContext(debug=true, space=''), ...)` to see
routing decisions specifically. The relational PCT Java harness itself prints no SQL on
failure — reproducing via `go()` + `ExecDebug` is the expected next step.

**Isolating one SDT function:** `runFunctionSdtTestsInIDE([MyFunction], [...dialects...],
debug())` — see `sql-dialect-translation.md`'s "iterate on specific functions" section.

**Interpreted vs. compiled divergence:** treat anything seen through the interpreter as a
hypothesis, not a finding — it has known defects (type-variable capture, `reactivate` not
constant-folding) that don't exist in the compiled/production path. Always confirm against
the real compiled suite before filing or fixing anything based on interpreter output.

**Wrong SQL vs. legitimately unsupported:** see
[expected-failures-howto.md § Classifying an exclusion](../../pct/expected-failures-howto.md#classifying-an-exclusion)
— the one rule worth repeating: `expected: X actual: Y` (wrong data, not an error) is never
an acceptable manifest exclusion.

---

## 7. Efficiency notes

- **Ship §1–§3 as a complete PR before starting §4–§5.** Pushdown is a pure optimization
  layered on afterward.
- **Don't do all dialects in one PR.** Ship the rejection guard (§5.2) everywhere
  immediately; add native rendering opportunistically, one dialect per PR.
- **Reuse the narrowest `DbExtension` hook** rather than overriding
  `selectSQLQueryProcessor` wholesale.
- **Grep before you design.** `git log --oneline --all -i --grep="<keyword>"` across both
  `legend-pure` and `legend-engine` surfaces the closest prior art.
- **Don't let a manifest exclusion rot.** Add the companion golden test in the same commit
  as the exclusion, every time.

---

## 8. Other areas to review once the feature works

None of these are on the critical path — they're where real features have silently
regressed because nobody checked them.

### 8.1 Grammar round-trip

If §1.3 added new syntax: parse it, recompose it, assert identical text.

### 8.2 REPL / DataCube autocomplete

If the feature should be discoverable interactively, add a handler under
`repl/autocomplete/handlers/` and wire it into `Completer.java`. Skip for pushdown-only,
non-user-invoked shapes.

### 8.3 Lineage — two separate mechanisms, different update rules

**Property-level lineage** (`propertyLineage.pure`, `scanBuildPropertyLineage`) dispatches by
exact function full-name through a map. **This fails silently**: an unregistered function
falls through to a default that scans its first argument as if it were a pass-through —
wrong attribution, no error. Add a `pair('your::full::function::path', ...)` entry for any
new dataset-reshaping function.

**Relational-AST-level lineage** (`relational/lineage/{scanColumns,scanRelations}/*.pure`) is
a closed `match()` over `RelationalOperationElement` subtypes — generic for most changes; you
only need a new case if §4 introduced a genuinely new subtype.

### 8.4 legend-sql inbound SQL support

Only relevant if external SQL clients should reach this feature — the reverse direction of
this whole guide (SQL text → Pure). Spans a separate grammar/parser
(`legend-engine-xt-relationalStore-postgresSql-grammar`), a SQL→Pure conversion
(`legend-engine-xt-sql-transformation`), and a reverse-PCT framework
(`legend-engine-xt-sql-reversePCT`) proving equivalence. **Purely additive and separately
scoped** — skip if your feature is Pure-only; this is genuinely as much work as §4 if it
should be reachable both ways.

### 8.5 New protocol/execution-plan node types

Only relevant if §4/§5 introduced a brand-new `ExecutionNode`/protocol subtype rather than a
field on an existing class (most features don't). Register it via the relevant
`*CompilerExtension`'s `getExtraValueSpecification...`/`getExtraExecutionNode...` methods —
an unregistered subtype fails Jackson (de)serialization, not silently.

### 8.6 CI module registration

A genuinely new Maven module (a new dialect's `-PCT` module, a reverse-PCT module) needs
registering in `.github/workflows/resources/modulesToTest.json`, or it builds and passes
locally forever while never running in CI.

### 8.7 Docs

Covered in the PR checklist (§9) — update this guide or the linked architecture docs if your
real experience diverged from what they say.

---

## 9. PR checklist (copy into your PR description)

- [ ] Confirmed the legend-pure prerequisite (native function and/or metamodel shape)
      already exists or is landing in a linked PR — see the
      [legend-pure guide](https://gitlab.aws.site.gs.com/data-engineering/legend-open-source/finos-legend-pure/-/blob/finos-master/docs/guides/adding-relational-sql-features.md)
- [ ] Identified whether the feature is a dataset operator or a scalar function (§1.1), and
      input/output examples written down before implementation started (§1.2) — including
      the expected SQL validated against raw H2/DuckDB (§1.2)
- [ ] Grammar/compiler changes only if genuinely new syntax is needed (§1.3); round-trip
      test included if so
- [ ] For a native function, `Handlers.java` return-type inference + matcher registered,
      with a matching line added to `handlers_dispatch_functions.txt` (§2.2); for a plain
      Pure-bodied function, confirmed no `Handlers.java` change is needed
- [ ] In-memory PCT passing before pushdown work starts (§3)
- [ ] `pureToSqlQuery` dispatch entry added, if this feature should push down (§4)
- [ ] SDT default (and/or native override) registered for every dialect the feature should
      work on via a direct Relation-API call, not just H2 — `useDialectTranslation` does not
      gate that path (§4.4)
- [ ] Every dialect in `legend-engine-xt-relationalStore-dbExtension/*` either renders the
      feature or explicitly rejects it — none left silently unhandled (§5.2)
- [ ] H2 and DuckDB implemented and PCT-passing first; further dialects classified and
      recorded per §3, not blanket-skipped
- [ ] Composition tests added alongside the single-operator tests, not deferred (§3)
- [ ] Lineage reviewed: a `propertyLineage.pure` dispatch entry added for any new
      dataset-reshaping function, and a new relational-AST node type (if any) added to
      `scanColumns`/`scanRelations` (§8.3)
- [ ] legend-sql (inbound SQL) support added, or explicitly confirmed out of scope for this
      feature (§8.4)
- [ ] New Maven modules (a dialect's `-PCT`, a reverse-PCT module) registered in
      `modulesToTest.json` (§8.6)
- [ ] Docs updated if this guide, the router/Pure-to-SQL doc, the SQL dialect translation
      doc, or the TDS-and-Relation doc are now stale
- [ ] If this feature spanned multiple sessions or a long-lived branch, confirmed a true
      `clean` rebuild (not just an incremental one resolving an already-installed jar) of
      every module touched, not just the newly-changed ones — see
      [CLAUDE.md § Isolate your build](../../../CLAUDE.md) for why this can surface a real,
      independently-reproducible bug that an incremental build silently hid

---

*Back: [Contributor Workflow Guide](contributor-workflow.md) · See also:
[Alloy Compiler](../architecture/alloy-compiler.md) ·
[Router & Pure-to-SQL](../architecture/router-and-pure-to-sql.md) ·
[SQL Dialect Translation](../architecture/sql-dialect-translation.md) ·
[TDS and Relation](../reference/tds-and-relation.md) ·
[Native Function How-To](../../pct/native-howto.md) ·
[PCT Expected Failures How-To](../../pct/expected-failures-howto.md) ·
[Testing Strategy § PCT](../testing/testing-strategy.md#5-pct-pure-compatibility-tests) ·
legend-pure: [Adding a Relational/SQL Feature](https://gitlab.aws.site.gs.com/data-engineering/legend-open-source/finos-legend-pure/-/blob/finos-master/docs/guides/adding-relational-sql-features.md)*
