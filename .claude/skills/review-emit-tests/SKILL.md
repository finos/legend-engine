---
name: review-emit-tests
description: "Review a legend-engine change for EMIT (Engine Model Integration Test) coverage: whether a change that needs EMIT models has them, and whether the models it adds or edits are sound. Use whenever reviewing a legend-engine diff, branch, commit, or pull request that changes production code a Legend-grammar model can observe (grammar, compiler, mappings, stores, connections, external formats, generations, services, test runners, persistence, activators, plan generation, routing, SQL generation), or that touches *.emit.yaml descriptors, emit-models fixtures, -emit modules, or the EMIT taxonomy. Run it alongside any other review of such a change, including /code-review."
---

# EMIT coverage review

A review answers two questions:

- **A.** Does the change need EMIT models, and does it have them?
- **B.** Are the EMIT models it adds or edits sound?

`docs/emit/emit-authoring.md` is the authority, and section numbers below refer to it: section 1.1
decides need, while sections 3, 4, 5, 10, and 11 judge soundness. The feature taxonomy is in
`docs/emit/emit.md` section 6.2. This review is static; run nothing unless step 4 calls for it.

## 1. Collect the change

```bash
git diff --name-status <base>...<head>
```

Use the PR's base, or the merge base with the upstream default branch. Sort the files into:

- **production**: `src/main/**`, including `.pure` under `src/main/resources`, ANTLR `.g4`
  grammars, and Java;
- **EMIT**: `*.emit.yaml`, files under any `*emit-models/` root, `*-emit` modules, `docs/emit/**`,
  and the server pom's `includedRelativeSubpaths`;
- **other tests** and **everything else**.

Read the PR description and any linked issue. They often state the bug's reproduction, or a
reason why no EMIT test was added.

## 2. Question A: is EMIT coverage needed, and present?

For each production change, work out what a model in Legend grammar could observe: which phase
(compile, test execution, plan generation, generation), and on what model shape. Then classify it
with section 1.1:

- **needs a model**: new model-level surface, a fix whose reproduction is a model, a new
  interaction, or a router-rewritten query shape the corpus lacks;
- **covered by an existing model**: name it, and check whether the change alters what that model
  should assert;
- **no EMIT test needed**: give the section 1.1 reason.

Look for coverage in the diff first (new or edited descriptors), then in the catalog:

```bash
git grep -l -e '<domain:capability>' -- '*.emit.yaml'
```

Weigh a stated "no EMIT test" reason against section 1.1, not against effort. "Hard to set up" is
not a reason; "EMIT cannot execute it" is, provided that the gap is recorded (section 11.3).

If the `engine-review` plugin is installed, its `review-impact` skill compares the corpus's SQL,
plans, and protocol JSON between base and head. A SQL or plan change it cannot see, because no
model has the shape, is the "query shape" case of section 1.1.

## 3. Question B: are the added or edited models sound?

Check each new or edited model against this list:

1. **It runs.** The module's test classpath covers every feature of the model (section 3.1). The
   descriptor sits under a root that a runner class loads. A new disambiguated root has its own
   runner and a server-pom `includedRelativeSubpaths` entry (section 8). A new module follows
   section 9.
2. **It is complete.** `name`, the file stem, and the source root agree. Every listed file exists,
   and every new `.pure` file is listed by some descriptor (section 2).
3. **It executes what it claims** (section 11.3). Each execution capability tagged in `features`
   is exercised by a test that asserts on data. A `Service` without `testSuites` is a plan-only
   probe; its `documentation` must say so and name the tracking issue (section 10.2).
4. **It would catch the bug.** For a fix, the model reaches the fixed code path, and its data
   makes the wrong answer differ from the right one (section 10.1). When this is in doubt and the
   author has not shown it, ask for evidence that the model fails without the fix.
5. **Its expectations are right.** No assertion encodes known-wrong behavior, and no test is
   disabled or expected to fail. Negative tests drive `EMITRunner` directly and carry a
   `failure-mode` tag (section 7).
6. **Its metadata is accurate** (section 4, step 4; sections 11.1 and 11.2). The description says
   what the model proves, and for a fix, what was broken. `features` are sorted entries from
   `emit.md` section 6.2 that name the specific capabilities exercised: a new or edited model
   does not use the legacy `mapping:mapping`. Any new entry is added to section 6.2 in the same
   change, under the domain of its concern. `stores` is present.
   `complexity` matches the count of non-scaffolding domains. Dialect and engine tags, and the
   declared connection type, follow section 11.4. A model harvested or added to close a coverage
   gap does not repeat another model's exact feature set (section 11.2).
7. **It is tidy.** Every `.pure` file has the Apache 2.0 header and a generic package.
   Dependencies stay within the module (section 5.4).
8. **Coverage did not shrink.** A deleted model, a removed test, or a loosened assertion needs a
   stated reason.

## 4. Optional verification

Run the suite only when a finding depends on it and the modules it needs are installed:

```bash
mvn test checkstyle:check@verify -pl <emit-module-path> -Dtest=<SuiteClass>
```

## 5. Report

Give each finding evidence: `file:line`, the hunk, or the code path. Use one of these labels:

- **missing**: the change needs EMIT coverage under section 1.1 and has none. Say what to add:
  the module and root, the model shape, and the features to tag.
- **unsound**: a model that can pass while the behavior is wrong, or that never runs (a
  compile-only tag, data that cannot tell answers apart, a wrong expectation, a model no runner
  loads).
- **metadata**: descriptor or taxonomy problems that mislead the catalog or the coverage report.

When the change needs no EMIT test, say so in one line with the section 1.1 reason, so the reader
can see the question was asked. If the review reports through a findings tool, file these
findings under a test-coverage category.
