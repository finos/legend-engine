# Final Steps
As the final step of your development, you should run the `Test_*_PCT.java` tests, which will pick up and run the PCT tests you defined in earlier steps. The steps below describe one method of running these tests while building.

## Important
> **_Obligatory Warning:_**
The next section should be the **Final Step** and should only happen once.
>
***Maven builds are expensive and should be avoided until absolutely necessary.***

## To Proceed
Run `mvn clean install` with tests to identify any tests that fail due to your new changes:

```
mvn clean install
```

Whenever you encounter a failing test:

1. **Determine whether the failure is expected.** If the adapter legitimately does not support the function (e.g. the SQL translation is not yet wired), it is an expected failure. Record it in the manifest so the test suite treats it as a known exclusion.

2. **If unexpected, fix the failure.**

3. Once fixed or excluded, use the **Resume Build From Specified Module** button to continue the build from where it
   left off (see image below).

![ResumeBuild](assets/resumeBuildbutton.PNG)

---

## Recording Expected Failures in the Manifest

Expected failures are recorded in **JSON manifest files** — one per function category per adapter

### Finding the Right Manifest

Manifests live directly inside the Pure code-repository directory that owns the adapter's PCT
function — i.e. the directory named by that module's `<repo-name>.definition.json` — so they are
browsable/editable from the Pure IDE, not sitting as a loose resource folder next to it:

```
src/main/resources/<repo-name>/<Category>Functions_manifest.json
```

Repositories that host several adapters (for example `core_external_test_connection`, which owns
MemSQL, Spanner and SQL Server) keep one `<adapter-key>` subdirectory per adapter to avoid
colliding filenames: `src/main/resources/<repo-name>/<adapter-key>/<Category>Functions_manifest.json`.

For example, for H2 (which owns its own repo, `core_relational_h2_pct`, in the same module):

```
legend-engine-xt-relationalStore-h2-PCT/src/main/resources/core_relational_h2_pct/
    EssentialFunctions_manifest.json
    GrammarFunctions_manifest.json
    RelationFunctions_manifest.json
    StandardFunctions_manifest.json
    UnclassifiedFunctions_manifest.json
    VariantFunctions_manifest.json
    ScenarioQuantFunctions_manifest.json
```

> **Exception — adapters without their own Pure repo.** The SqlServer, Spanner, and MemSQL
> `-PCT` modules have no `.pure` sources or repo of their own; they exercise the shared generic
> adapter function that lives in `core_external_test_connection`
> (`legend-engine-xt-relationalStore-PCT/legend-engine-pure-functions-relationalStore-PCT-pure`).
> Their manifests live there instead, e.g.
> `.../legend-engine-pure-functions-relationalStore-PCT-pure/src/main/resources/core_external_test_connection/relational-sqlserver/`.
> Similarly, the JavaPlatformBinding `-PCT` module's manifests live with its adapter's real repo,
> `core_java_platform_binding`, in the sibling `legend-engine-xt-javaPlatformBinding-pure` module.

The `MANIFEST_PATH` constants in the adapter's test class (e.g. `Test_Relational_H2_PCT.java`) list the exact paths if you are unsure which file to edit.

Each adapter names its manifest directory with a `PCT.manifestDirectory` tag, so a new adapter needs
one too. See [Running manifests in Pure IDE Light and the LSP](running-manifests.md) for the
repository paths, test scopes, and the Surveyor calls that run a manifest with its expected failures.

**Don't confuse this with the generated `pct-reports/*.json` files** under each PCT module's
`target/classes/pct-reports/` — those are build output (gitignored, under `**/target`), a
per-run pass/fail snapshot regenerated on every build. The manifest under `src/main/resources`
is the only one that's tracked and the only one you ever hand-edit; there is nothing to update
in `target/` regardless of how a test run turns out.

### The Manifest Format

A manifest file looks like this:

```json
{
  "adapter": "meta::relational::tests::pct::h2::testAdapterForRelationalWithH2Execution_Function_1__X_o_",
  "exclusions": [
    {
      "test": "meta::pure::functions::collection::tests::at::testAt_Function_1__Boolean_1_",
      "expectedError": "\"->at(...) function is supported only after direct access of 1->MANY properties\""
    },
    {
      "test": "meta::pure::functions::collection::tests::at::testAtWithVariable_Function_1__Boolean_1_",
      "expectedError": "\"->at(...) function is supported only after direct access of 1->MANY properties\""
    }
  ]
}
```

| Field | Description |
|-------|-------------|
| `adapter` | The Pure adapter function path (do not change this). |
| `exclusions` | Array of individual test exclusions. |
| `exclusions[].test` | The fully-qualified Pure test function path. |
| `exclusions[].expectedError` | The error message (or substring) the test is expected to produce. |

> **Each test must be listed individually.** There is no package-level shorthand — even if many sibling tests fail for the same reason, each needs its own entry.

### Getting the Copy-Paste Snippet from a Failing Test

When a PCT test fails, the test runner prints the JSON snippet for you. Paste it directly into the `exclusions` array of the appropriate manifest file:

```
PCT expected-failure mismatch for meta::pure::functions::collection::tests::add::testAdd_Function_1__Boolean_1_
  expected : (none - no exclusion for this test)
  actual   : [unsupported-api] The function 'array_append' (state: [Select, false]) is not supported yet
To record this as an expected failure, set the exclusion in the manifest to:
{
  "test" : "meta::pure::functions::collection::tests::add::testAdd_Function_1__Boolean_1_",
  "expectedError" : "[unsupported-api] The function 'array_append' (state: [Select, false]) is not supported yet"
}
```

`expectedError` is matched as a substring, so where the message carries a volatile tail — a source
line and column, a timing, generated Java — trimming it is both safe and more durable than pasting
the whole thing.

##### Example: Adding Expected Failures

Open the correct manifest and add the entry to the `exclusions` array:

```json
{
  "adapter": "meta::relational::tests::pct::postgres::testAdapterForRelationalWithPostgresExecution_Function_1__X_o_",
  "exclusions": [
    {
      "test": "meta::pure::functions::relation::tests::zscore::testZScore_Nulls_Function_1__Boolean_1_",
      "expectedError": "Postgres throws type error on non-numeric values"
    },
    {
      "test": "meta::pure::functions::relation::tests::pivot::testPivot_Function_1__Boolean_1_",
      "expectedError": "Pivot not yet supported"
    }
  ]
}
```

> **Note on CTE-related errors in PCT-relational:** stores that reject common table
> expressions only produce `"Common table expression not supported on DB <X>"` errors
> for PCT tests whose Pure expression contains top-level `let` statements. The PCT
> relational adapter wraps multi-statement bodies in `eval()`, which triggers
> `processFunctionDefinition` to lift each top-level `let` into a `CommonTableExpression`.
> Structurally similar tests without `let`s skip this path and surface a different error
> (typically `"pivot is not supported"`, `"function not supported yet: <fn>"`, or a
> column-resolution error from the SQL engine). Do not copy expected-failure messages
> between sibling tests without confirming the expression's multi-statement shape. See
> [../engineering/architecture/router-and-pure-to-sql.md](../engineering/architecture/router-and-pure-to-sql.md#441-multi-statement-bodies-and-cte-generation)
> for the code path.

---

## Classifying an exclusion

A manifest entry records *that* a test is excluded, not *why*. The two causes need opposite
responses — one is a permanent property of the database, the other is a bug of ours sitting behind
a green build — so classify every exclusion you add.

Read the cause off the shape of `expectedError`:

| `expectedError` shape | Cause | Qualifier |
|---|---|---|
| `[unsupported-api] ... is not supported yet` | The function is not wired for that dialect. Nothing about the database prevents it. | `needsImplementation` |
| `Couldn't find DynaFunction to Postgres model translation for X()` | Missing `toPostgresModel` arm. | `needsImplementation` |
| A `java.sql.SQLException` or engine parse error | The database genuinely cannot express it. | `unsupportedFeature` |
| `expected: X actual: Y`, or `Assert failed` | **We emit SQL that runs and returns the wrong answer.** | `needsImplementation` unless provably impossible |

That last row is the dangerous one: the query succeeds and the user gets wrong data. Never file it
as `unsupportedFeature` without showing the engine cannot do it.

**Evidence rule.** A `needsImplementation` classification is only accepted alongside a companion
SQL-generation golden test — in the dialect's `sqlQueryToString/tests/` directory, e.g.
`testDuckDBSQLGeneration.pure` — asserting the SQL we currently generate, with a comment naming
the defect. These run without a database, so they are cheap. The fixer then edits the golden
expectation and deletes the manifest entry in the same commit, which keeps the label from rotting.

**Do not add a `qualifiers` key to a manifest.** `PCTManifest$PCTManifestExclusion` has only
`test` and `expectedError`, and `PCTManifestLoader` uses a bare `ObjectMapper` — an unknown
property throws and takes down that adapter's entire suite. Until the upstream `legend-pure` change
lands, classification lives in prose next to the feature it covers; see
[../engineering/reference/regex-portability.md](../engineering/reference/regex-portability.md#exclusion-classification)
for a worked example.

**Sizing the change.** Only Snowflake and Databricks carry the `pct-cloud-test` profile; the other
sixteen PCT modules run in the default build, several via Testcontainers. A newly added
`<<PCT.test>>` in a broadly scoped repository therefore needs exclusion entries across roughly a
dozen manifests in the same commit. Stage new test families one axis per PR.

---

Once all failures are fixed or recorded in the manifests and the build succeeds, you are ready to submit your PR. If your change is relied upon by downstream repos you will need to import and test the SNAPSHOT build there as well.
