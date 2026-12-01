---
name: add-emit-tests
description: "Decide whether a legend-engine change needs EMIT (Engine Model Integration Test) models, then place, write, and verify them. Use when implementing or fixing anything a model written in Legend grammar can observe: grammar elements or options, compiler behavior, mappings (relational, relation ~func, M2M), stores and connections, external formats and bindings, model/file/artifact generation, services and their tests, function tests, persistence, function activators, data spaces, plan generation (including M2M plan Java), routing, or query shapes the router rewrites. Also use when asked to add or fix an EMIT test, a *.emit.yaml descriptor, an emit-models fixture, or an -emit module."
---

# Adding EMIT tests

EMIT runs a model written in Legend grammar through parse, compile, model generation,
file/artifact generation, test execution, and plan generation. Two documents are the authority,
and this skill is the procedure over them:

- `docs/emit/emit-authoring.md`: when, where, and how to write a model. Section numbers below
  refer to it.
- `docs/emit/emit.md`: the framework design, and the feature taxonomy in its section 6.2.

## 1. Decide, early

Apply section 1.1 to the change and settle on one outcome:

- **Add a model**: new model-level surface, a fix whose reproduction is a model, a new
  interaction, or a router-rewritten query shape that no model has yet.
- **Update a model** that already covers the behavior, when the change alters what it should
  assert.
- **No EMIT test**, for one of the reasons section 1.1 lists. Write that reason as one line in
  the PR description, so a reviewer can see it was considered.

Decide before the implementation is finished. For a fix, the model is most convincing when it is
written first and seen failing.

Search the catalog before adding anything (section 11.2 on duplicates):

```bash
git ls-files '*.emit.yaml' | grep -v harvested-emit-models    # authored models
git grep -l -e '<domain:capability>' -- '*.emit.yaml'          # models tagged with a feature
```

Read two or three models in the target root before writing. They show the grammar, data, and
assertion style the suite already uses.

## 2. Place

Use the table in section 3.1. The module must have every feature of the model on its test
classpath, and the root you use decides which `*EMITTests` runner class picks the model up.

- Several modules host only a harvested corpus so far (end of section 3.1). The first authored
  model in one of them also adds an `emit-models/` root and a runner class (section 8).
- A new disambiguated root also needs its own runner class and an `includedRelativeSubpaths`
  entry in `legend-engine-server-http-server/pom.xml` (section 8).
- A new module follows section 9.

## 3. Write

Follow section 4, steps 1 to 4. These points are where most models go wrong:

- **It must execute what it claims** (section 11.3). Give mappings and services test suites
  whose assertions compare data. Never tag an execution capability on a fixture that only parses
  and compiles it. If EMIT cannot execute it, record the gap in a related descriptor or in the
  commit message instead.
- **The data must tell wrong answers apart** (section 10.1). List how the shape could go wrong
  (a dropped branch, a merged or duplicated join, a lost null side) and add rows that make each
  wrong answer differ from the right one.
- **Never assert a wrong result, and never add a failing test** (section 10.2). A shape that is
  wrong today becomes a probe: a `Service` with no `testSuites`, whose `documentation` names the
  tracking issue or `ToFix` test.
- **Descriptor** (section 4, step 4; section 11.1): `name` equals the file stem and the source
  root; `description` says what the model proves, and for a fix, what was broken; `features` are
  sorted `domain:capability` entries from `emit.md` section 6.2, naming the specific capabilities
  exercised rather than the legacy `mapping:mapping`; `stores` is always present (`[]` when there
  is no store); `complexity` follows from the number of non-scaffolding domains; dialect and
  engine tags follow section 11.4.
- **A capability missing from the taxonomy** gets a new row in `emit.md` section 6.2 in the same
  change, under the domain of its concern ("Evolving the Taxonomy" in that section).
- **Every `.pure` file** starts with the Apache 2.0 header and uses a generic package (`demo::`,
  `test::`).
- **Shared models** are referenced with `dependencies: - source: <shared>.emit.yaml` and must sit
  in the same module as their consumers (section 5.4).
- **Relational connections**: declare the type that the phase using the connection will actually
  run, as section 11.4 describes.

## 4. Verify

The EMIT module resolves the engine modules it tests from the local Maven repository, so install
the modules you changed first, following `CLAUDE.md` (clean builds, and its isolation advice).
Then run the suite:

```bash
mvn test checkstyle:check@verify -pl <emit-module-path> -Dtest=<SuiteClass>
```

- `<SuiteClass>` is the runner for your root, e.g. `RelationalEMITTests` or `M2MEMITTests`.
  Name the `verify` execution: a bare `checkstyle:check` ignores the project's `checkstyle.xml`.
- Every phase task of the new model must pass. A failure message includes the per-phase summary.
  A `<element> / No Test Runner` task means the module lacks the runner for that element type
  (section 9).
- The suite's test count should rise by the new model's tasks, and nothing else should change.
  Never let a suite's count drop.
- **For a fix, watch the model fail without the fix.** Run it before installing the fixed
  modules, or with the fix reverted, and check that it fails for the reason the fix addresses.
  When that costs too much (a Pure module's clean build can take a long time), say in the PR that
  it was not done; do not claim it.

## 5. Report

In the PR description, list each new or updated model and what it proves, or give the one-line
section 1.1 reason why the change has no EMIT test.
