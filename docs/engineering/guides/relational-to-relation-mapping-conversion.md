# Converting Relational Mappings to Relation Mappings

> **Audience.** Engine developers migrating classic `Relational` class mappings to `Relation`
> (`~func`) class mappings, or extending the converter. Read
> [`relation-mapping.md`](../architecture/relation-mapping.md) first for the target DSL.

The converter lives in `core_relational/relational/transform/toRelationMapping/` (package
`meta::relational::transform::toRelationMapping`). It walks a **compiled** `Mapping` and returns the
protocol (`meta::protocols::pure::vX_X_X`) of an equivalent mapping: one generated relation `Function` per class
mapping plus the `Mapping` that binds them, along with a list of diagnostics. The result holds no grammar
text; a client renders the elements with the grammar composer.

```pure
let result = meta::relational::tests::MyMapping->convert();          // STRICT, default names
$result.functions;           // protocol Function elements, one per converted class mapping
$result.mapping;             // protocol Mapping of RelationFunctionClassMapping, EnumerationMapping, ...
$result->diagnosticsText();  // one line per diagnostic
$result.unconvertedSetIds;   // sets left out of the output
```

`convert(mapping, ^ConversionConfig(mode = ConversionMode.LENIENT, mappingPath = ..., functionPackage = ...))`
controls the mode and the generated element names. By default the mapping is `<path>Relation` and the
functions live in the package `<path>Functions`.

## Endpoint

`POST pure/v1/compilation/autofix/transformRelationalToRelationMapping`, next to the TDS to Relation autofix and
served from `legend-engine-xt-relationalStore-http-api`. The request:

```json
{
  "model": { "_type": "data", "elements": [] },
  "mapping": "my::ClassicMapping",
  "mode": "STRICT",
  "mappingPath": "my::ClassicMappingRelation",
  "functionPackage": "my::ClassicMappingFunctions"
}
```

`model` is any `PureModelContext` and must compile: the endpoint loads it as the autofix endpoint does, so a model
that does not compile fails the request, and so does a `mapping` that is not in it. `mode` is `STRICT` (default) or
`LENIENT`; `mappingPath` and `functionPackage` default as above. The response:

```json
{
  "elements": { "_type": "data", "elements": [ "...Function...", "...Mapping...", "...SectionIndex..." ] },
  "diagnostics": [ { "code": "...", "severity": "WARNING", "setId": "...", "property": "...", "message": "..." } ],
  "unconvertedSetIds": [ "..." ]
}
```

`elements` is a `PureModelContextData` of the generated functions and the mapping, with a section index that
carries the imports the rendered text needs. The converted elements are not compiled on the request path; compile
them together with the original model (the Java tests do). The grammar composer renders them back to text.

## Design decisions

- **Protocol in, protocol out, built in Pure.** The endpoint takes protocol and returns protocol, and the converter
  builds the protocol objects directly instead of grammar text. One representation means the composer and the
  compiler consume exactly what the endpoint returns; a client renders text from `elements` when it wants it.
- **Diagnostics are the only record of what is not converted.** Protocol elements carry no comments. A property that
  cannot be converted is absent from its class mapping, an unconverted set is absent from the mapping, and the
  diagnostic names the set and the property and carries the original classic expression. A mapping with gaps
  compiles and nothing in its elements marks it incomplete, so a client has to show the diagnostics.
- **The steps are those of the TDS to Relation autofix.** Load the model (which compiles it), look up the mapping,
  call the generated Pure function, serialize the protocol with `alloyToJSON`, read it back with the standard
  mapper. There is no validate option and the output is not compiled on the request path.
- **The endpoint is in the relational store module.** The converter is in `legend-engine-xt-relationalStore-core-pure`
  and core modules cannot depend on extension modules, so the autofix path is served from
  `legend-engine-xt-relationalStore-http-api`. The new class and the TDS autofix share the class-level path and Jersey
  merges them.
- **The response carries a section index, explicit class mapping ids and an empty `target` on property mappings.**
  The section index holds the imports the composed text needs. The ids and the empty `target` are what the engine's
  own metamodel-to-protocol transfer emits.
- **`modelJoin` is model-level.** It resolves its target by class, which must have exactly one root class mapping;
  there is no target set id. A target in a different included database without store substitution is not converted.
  These are properties of `modelJoin`, not gaps of the converter.
- **Nested embedded blocks are not converted.** The engine cannot route a nested embedded Relation mapping. The
  manual modelling is a separate class mapping reached with `Inline`.
- **Aggregates over a join chain are not supported.** In a `~groupBy` or `~distinct` class mapping a join inside a
  property expression is not mapped (`JOIN_IN_EXPRESSION`).
- **A `sort` step is accepted and has no effect.** Joins match by primary key, so row order cannot change a mapped
  value. The converter emits no `sort`.
- **legend-pure owns the Relation-mapping join rules**, including which steps may precede the first join
  (`extend`, `filter`, `select`, `rename`, `sort`). The converter emits the forms legend-pure and the engine accept
  and adds no workaround for an engine gap beyond those listed in §7.
- **Includes are kept, not converted.** Convert each included mapping separately. An include that substitutes
  several stores keeps the first substitution (`INCLUDE_SUBSTITUTIONS_DROPPED`), because the protocol include
  carries one.
- **Operation sets.** `union_`, `inheritance_` and `special_union` over converted leaves are converted; any other
  operation is `UNSUPPORTED_SET_TYPE`. Routing an operation set over Relation class mappings needs the router to
  route each leaf's relation function first (`storeContractForSetImplementation` in `cluster.pure`).
- **The composer renders the output faithfully.** A property whose whole body is a string constant is composed in
  parentheses (`p: ('abc')`), because a bare quoted string reads as a quoted column name. An inline embedded property
  mapping with no property mappings composes as `p () Inline [id]`.
- **Every test runs in CI, and none renders converter output as text.** See §5.

## 1. Guarantees

- **Deterministic.** The output depends only on the compiled mapping and the store metadata (primary
  keys, nullability, column types). Sets keep their declaration order, joins are named after their
  join path, and running the converter twice produces identical protocol.
- **No guessing.** Every construct either converts by a fixed rule or produces a diagnostic. A set
  with any `ERROR` diagnostic is absent from the mapping and listed in `unconvertedSetIds`; operation
  sets over it are absent too, and `modelJoin`s and `Inline`s that target it are not mapped, with a
  warning.
- **Lazy or not at all.** A join a `Relational` property mapping reads is only applied when a query
  touches the property. The converter keeps that: a property it cannot express with a lazy join is
  absent from its class mapping, with a WARNING that names the property and carries the original
  classic expression, rather than joined eagerly into the relation function. The diagnostic is the
  only record of an unmapped property or set.
- **Strict vs lenient.** The modes differ only for *semantic-risk* rules, conversions that are
  expressible but can change results on some data (`concat`). They are `ERROR` in `STRICT`
  and `WARNING` in `LENIENT`. Everything else behaves the same in both modes.

## 2. The shape of a converted class mapping

A classic set joins lazily: a join in a property mapping is applied only when a query touches the
property. A relation function is evaluated up front. The converter therefore puts into the function
body only what applies to every query (the `~filter` and its joins, a view's own joins), and maps
properties lazily. The shapes are shown as the grammar composer renders the protocol:

```
#>{db.MAIN}#                                  main table (a view is inlined, see §3)
  ->join(<target>->project(~[P__COL: ...]), JoinKind.LEFT | INNER, {l, r | <join condition>})   ~filter joins only
  ->filter(x | <~filter>)
  ->extend / groupBy / select + distinct      only for ~groupBy / ~distinct sets

column:      COL  or  $row.COL ... expression
joined:      $src->navigationJoin(<target>, {l, r | <join condition>})->...->navigationJoin(...).COL
expression:  if($src->navigationJoin(...).COL == 'Y', | true, | false)   (chains inside the expression)
class:       modelJoin({s, t | <condition over the two classes' properties>})
```

- **Joined columns in the body are renamed** `<join path>__<COLUMN>` so they never clash with the main
  table's columns (relation `join` requires disjoint names). Only referenced columns are projected.
- **Join targets are shared by path.** Properties reaching the same join path get the same
  `navigationJoin` target (one `->extend(~[...])` with every value computed on that path), so the
  engine joins once and all of them read the same target row, like the classic join-tree merge. This
  matters for to-many joins: separate joins would combine every value of one property with every value
  of another.
- **A class mapping with an embedded block or an `Inline` property mapping is written with an explicit
  `[id]`**, the default id (the class path with `::` replaced by `_`), because legend-pure derives the
  embedded set ids from the root class mapping's id and produces `null_<property>` when there is none.
- **`~primaryKey` is emitted whenever the table has a primary key**, from `resolvePrimaryKey` (group-by columns
  for `~groupBy`, all selected columns for `~distinct`), because primary-key inference over joins is not reliable.
  A class mapping over a table without a primary key has no `~primaryKey`. An inherited join chain joins back to
  the extending class mapping's rows on the declaring class mapping's primary key.

## 3. Conversion rules

| Classic construct | Converted to |
|---|---|
| Column, `scope(...)`, DynaFunction expression | `$row` expression (bare column name when possible), via the DynaFunction table in `dynaFunctions.pure` |
| `EnumerationMapping X: op` | `EnumerationMapping X : <expr>`; enumeration mappings are copied |
| `+local: T[m]: op` | `+local: T[m]: <expr>` |
| Embedded `p( ... )` | embedded `p ( ... )`. An embedded block inside another embedded block is not converted: the nested block is not mapped (`EMBEDDED_NESTED_BLOCK`) and the outer block keeps its other properties, because the engine cannot route a nested embedded Relation mapping. The manual modelling is to map the inner block as a separate class mapping and reach it with `Inline` |
| Inline embedded | `p () Inline [id]` (INFO: the target is evaluated against the owner's relation) |
| `~mainTable` / inferred main table | `#>{db.[schema.]TABLE}#` of the database the class mapping refers to (the table is resolved through its includes) |
| View as main table or join target | inlined: base relation, view joins (including joins inside view columns), `~filter`, then `~groupBy` (`extend` keys + `groupBy`, or `select` + `distinct` when there are no aggregates) or `~distinct`, then `extend`/`select` to the view's column names; a view column's type is its expression's type |
| `~filter F`, MultiGrainFilter | `->filter(x | <F>)` |
| `~filter @J \| F`, `(INNER) @J \| F` | `->join(..., LEFT / INNER, ...)->filter(...)` |
| Primitive through `@J1 > @J2 \| col` (to-one or to-many) | `$src->navigationJoin(...)->navigationJoin(...).col`, with `JoinKind.INNER` on every `(INNER)` hop. An INNER hop after the first keeps the source row and leaves the property empty when it finds no row, as `Relational` does |
| Expression over one join path, `f(@J \| col)` | folded into the target, `navigationJoin(<target>->extend(~[_p: r \| f($r.col)]), ...)._p`, when the expression gives NULL whenever the joined columns are NULL (checked with SQL's three-valued logic); a row with no match then gets the same NULL as in `Relational` |
| `case(<own columns>, @J \| col, sqlNull())` | a filter step on `$src` ahead of the first join: `$src->filter(x \| <condition>)->navigationJoin(...)...col`. A source row whose condition is false or null gets no joined row and keeps its instance, like the `case`'s `sqlNull()` branch |
| Any other expression with joins (a default when no row matches, several join paths, own columns mixed in) | the expression with each `@J1 > @J2 \| col` replaced by the chain `$src->navigationJoin(...)->navigationJoin(...).col` (INNER per hop as above), e.g. `if($src->navigationJoin(...).CODE->toOne() == 'Y', \| true, \| false)`. The expression is evaluated on the source row, so a row with no joined row gets the expression's value, as in `Relational`, and each join is added only when a query reads the property. In a `~groupBy` or `~distinct` class mapping the property is not mapped (`JOIN_IN_EXPRESSION`): the function body keeps only the property columns |
| `~groupBy(k...)` with aggregate properties | `->groupBy(~[keys], ~[prop: x | <arg> : y | $y->sum()])` for `sum`, `count`, `average`/`avg`, `max`, `min` |
| `~distinct` | `->extend(~[prop: x | <computed expr>])->select(~[...])->distinct()`; properties that are plain columns keep the column name |
| `extends` | `extends [<parent>]` when the parent is a class mapping of this mapping of the same class or of the class's single direct superclass, over the same main table and with the same `~groupBy`/`~distinct`. The child keeps its own `~func` (the main table and the `~filter` it resolves, its own or the inherited one) and `~primaryKey`, and maps only what it declares itself: its own and overriding property mappings, and the local properties they use (locals are not inherited, and a child's property cannot read a parent's local). Inherited property mappings keep the parent as owner and source, and read their columns by name from the child's relation. A child with no property mapping of its own (a `~filter` only, say) gets a local property `+_pk_<COLUMN>` on its first primary key column (its first column when the table has no primary key), because the engine's compiler fails on a class mapping without property mappings; a local property is not a queryable property of the class. A child of a class mapping that is not converted is not converted either (`EXTENDS_PARENT_UNCONVERTED`). Any other `extends` (several superclasses, another main table or shape) is flattened: filter, group-by, distinct, primary key and property mappings are resolved through the chain and written out in full |
| `union_` / `inheritance_` / router operations | kept as `Operation` sets over the converted leaves |
| Class-valued `@J`, `AssociationMapping`, self join | `modelJoin({s, t \| <condition>})` on each side's class mapping (a `modelJoin` on each side is used instead of an `XStore` between two Relation class mappings). Join columns become `$s.<prop>` / `$t.<prop>`, reusing a property that maps exactly that column, otherwise a synthesized `+_fk_<COLUMN>` local property. The target must be the single root class mapping of the property's class and, when it is not converted here, must map the join columns; otherwise the property is not mapped (see the next rows for the cases that need manual modelling) |
| Class-valued `@J` whose target class mapping maps a strict subclass of the property's class | an extra Relation class mapping for the property's class, over the target's relation, with the target's `~filter` in its function, the properties the subclass mapping gives to the property's class and the join key as a local `+_fk_` property; the extra class mapping is a root (`*`) and the subclass mapping stays. Only when the mapping and its includes have no root class mapping of the property's class and one target set serves the class; otherwise `MODEL_JOIN_TARGET_NOT_ROOT` or `MODEL_JOIN_AMBIGUOUS_ROOT`, which need manual modelling: make exactly one class mapping of the class a root in the closure, or retype the property to a subclass owned by this mapping with its own Relation class mapping |
| Class-valued `@J` whose target class mapping maps no property to the join column | not mapped, with `MODEL_JOIN_TARGET_COLUMNS`, which names the column and the prerequisite: a local `+<name>` key property on the target class mapping. The converter does not change a class mapping it does not convert |
| Class-valued `@J1 > @J2` | `modelJoin` on `+_fk_` key properties, one per column the last join reads from the intermediate table, each computed by the same `navigationJoin` over the leading hops. The engine merges identical `navigationJoin`s into one join, so keys over several columns come from the same intermediate row. The keys are declared `[0..1]` even when the intermediate join is to-many: a `[*]` key does not generate SQL inside the condition |
| Class-valued join whose last join is `(INNER)`: `(INNER) @J`, `@J1 > (INNER) @J2` | the keys are read through the whole chain, ending with `navigationJoin(<target table accessor>, JoinKind.INNER, {l, r \| <last join>})`, one `+_fk_` key per target column the last join reads; the `modelJoin` compares each key with the target's property for that column. A row with no target row then gives no key, so it adds no row and does not count for `isEmpty`, as in `Relational`. This needs every target column of the last join to be compared directly (`=`, `<>`, `<`, ...), so that a matched target row has a value in each, and the property not to be in an embedded block (a local property there is not visible to `modelJoin`); otherwise the `(INNER)` is dropped (`MODEL_JOIN_INNER`). Neither grammar accepts a join type on the first join of a property mapping, so `(INNER)` only occurs on a later join of a chain; the converter applies the rule to any length |
| Class-valued `@J \| col` | treated as `@J` (WARNING): `Relational` navigates the join to the target class mapping and ignores the column |
| Class-valued `@J` inside an embedded block | `modelJoin` in the embedded block when the key is a property of the embedded class that maps the join column. When the key needs a local property (a local property declared in an embedded block is not visible to `modelJoin`), the block becomes a class mapping of the embedded class over the owner's relation, holding the block's properties, the `+_fk_` locals and the `modelJoin`, and the owner maps `prop () Inline [<Owner>_<prop>]`; the first such class mapping of a class is marked `*` when the mapping and its includes have no root of that class. A block is only turned into a class mapping when at least one of its `modelJoin`s converts; otherwise it stays an embedded block, and the properties that do not convert are not mapped. Two inline sets reaching the same to-many target multiply the rows of one query. |
| `Otherwise([id]: @J)` | `modelJoin` to the otherwise target; the embedded part is dropped (INFO) |
| `EnumerationMapping` with a repeated enum value or a source value listed under several enum values | entries reduced to what `Relational` decodes: a repeated enum value replaces the whole earlier entry, a source value belongs to the last enum value listing it, an entry left without source values is dropped (INFO `ENUMERATION_ENTRIES_REDUCED`; that enum value then has no source values) |
| `EnumerationMapping` with the empty string as a source value | the property is read as `if($row.COL->isEmpty(), \| '', \| $row.COL->toOne())`: `Relational` maps a null source to that enum value, `CASE ... IN ('')` does not (INFO `ENUMERATION_EMPTY_SOURCE`) |
| `~filter` of a class mapping reached through `Inline` | the conjuncts on the main table stay in the `~func`; a bare conjunct on another table is dropped, because `Relational` ignores the filter on the inline path and the bare filter is invalid SQL when the class mapping is queried itself (a joined filter, `@J \| F`, is kept) |
| Enum property without an `EnumerationMapping` | a generated `EnumerationMapping` that maps each value from its own name (WARNING) |
| `EnumerationMapping` with string source values on a numeric column | the column gets `->toString()`. A Relation mapping applies the enumeration mapping in SQL (`CASE ... IN (<source values>)`), so the source values must have the column's type; a `Relational` mapping applies it to the fetched value, where `50` matches `'50'` |
| `notEqual(a, b)`, `not(equal(a, b))` | `$a->isNotEmpty() && ($a != $b)`, with a presence check for each operand that can be null (a nullable column or a function of one). Pure `==`/`!=` treat an empty value as an ordinary value (`[] != 'X'` is true, rendered as `IS DISTINCT FROM`), while SQL `<>` is never true for a null operand; the presence check gives the `<>` result. In a projected Boolean property the presence check turns a NULL comparison into `false`, where `Relational` gives NULL; filters treat the two alike |
| Nullable column to a `[1]` property | `->toOne()` (no-op in SQL generation), WARNING |
| `Integer`/`Float`/`Decimal` mismatch, `Date` to `StrictDate`/`DateTime` | `->cast(@T)` (no-op in SQL generation) |
| Number to a `String` property | `->toString()` |
| `String` or `Integer` to a `Boolean` property | `== 'true'` / `== 1`, as the relational result conversion would (WARNING); `case(..., 'true', 'false')` becomes `true`/`false` |
| Milestoned tables | nothing to do: the accessor applies milestoning, and the temporal columns stay in the output; the engine reads every milestoned table a `navigationJoin` chain reaches at the query's dates |
| Mapping includes | kept as mapping includes; included mappings are not converted (WARNING) |

### DynaFunction translation

`dynaFunctions.pure` holds one `DynaRule` per DynaFunction name. Each rule renders a Pure expression
that pure-to-SQL turns back into the same DynaFunction. The rules apply `->toOne()` to operands of
functions that need `[1]`; `toOne` is a no-op in SQL generation and keeps `==` and comparisons on the
plain `equal`/`greaterThan` DynaFunctions instead of their null-safe variants (`notEqual` needs the
presence checks in §3 instead). `case(c1, v1, c2, v2, ..., default)` becomes one multi-branch
`if([pair(|c1, |v1), pair(|c2, |v2)], |default)`, and a single condition a plain `if(c, |v, |default)`;
both render as one `CASE`. With an even number of arguments `Relational` drops the last condition and
uses the last value as the `ELSE`, and so does the converter.

`equal` between two operands that can be null becomes `$a->isNotEmpty() && ($a == $b)`. Pure `==` is true
when both operands are empty, which in a join condition matches a row with a null key (for example a row
whose leading join found no row) to every target row with a null in the compared column, while SQL `=` is
never true for a null. An operand can be null when it is a nullable column or a function of one. A
comparison with a literal, or with an operand over required columns only, needs no check. The source keys
of a `modelJoin` read through a join chain are declared `[0..1]`, so they count as nullable. In a projected
Boolean property the presence check turns a NULL comparison into `false`, where `Relational` gives NULL;
filters treat the two alike.

`plus`, `minus` and `times` apply `->toOne()` (a no-op in SQL generation) to nullable operands, which the
engine's compiler requires; `times` with a `Decimal` operand has no translation
(`UNSUPPORTED_DYNA_FUNCTION`). `substring(s, start, length)` counts from 1 in SQL, while Pure
`substring(start, end)` counts from 0 with an exclusive end, so it becomes
`s->substring(start - 1, start - 1 + length)`, folded for integer literals.

A function or arithmetic operand over one alias, or over both (`plus(l.A, r.B) = r.ID`), stays in the join
condition (`{l, r | ($l.A->toOne() + 1) == $r.B->toOne()}`) and in a `modelJoin` condition; the engine and
legend-pure compile both. `isNull`/`isNotNull` become `isEmpty`/`isNotEmpty` (same SQL).

## 4. Diagnostics

| Code | Severity | Meaning |
|---|---|---|
| `SEMANTIC_CHANGE` | ERROR in strict mode, WARNING in lenient mode | `concat` (string `+` renders via joinStrings, whose null handling can differ); one per property, however often the expression uses it |
| `JOIN_IN_EXPRESSION` | WARNING | A join inside the expression reads no column, or the expression reads joins in a `~groupBy` or `~distinct` class mapping; the property is not mapped |
| `MODEL_JOIN_TARGET_NOT_FOUND`, `MODEL_JOIN_TARGET_NOT_ROOT`, `MODEL_JOIN_AMBIGUOUS_ROOT`, `MODEL_JOIN_UNSUPPORTED_TARGET`, `MODEL_JOIN_TARGET_COLUMNS`, `EMBEDDED_MODEL_JOIN_KEYS`, `ASSOCIATION_TARGET_MISMATCH` | WARNING | A class property cannot be written as a `modelJoin` (see the message); the property is not mapped |
| `EMBEDDED_NESTED_BLOCK` | WARNING | An embedded block nested in another embedded block is not converted; the block is not mapped (§3) |
| `MODEL_JOIN_DROPPED`, `INLINE_DROPPED`, `ASSOCIATION_SOURCE_NOT_CONVERTED` | WARNING | The other end is not converted; the property is not mapped |
| `EMBEDDED_NOT_MAPPED` | WARNING | No property of an embedded block converts; the embedded property is not mapped |
| `UNSUPPORTED_JOIN_PROPERTY`, `UNSUPPORTED_JOIN_PATH`, `UNTRANSLATABLE_JOIN_PROPERTY` | WARNING | A joined property cannot be translated; the property is not mapped |
| `MODEL_JOIN_INNER` | WARNING | `(INNER)` on a class join is dropped: `modelJoin` has no join kind, and the last join reads a target column other than in a comparison, or the property is in an embedded block, so it cannot become an INNER key hop (§3) |
| `NULLABLE_TO_REQUIRED`, `BOOLEAN_COERCION`, `ENUMERATION_BY_NAME`, `CLASS_JOIN_COLUMN_IGNORED`, `COLUMN_RESOLVED_BY_NAME` | WARNING | A conversion rule from §3 was applied; see the message |
| `INCLUDES_NOT_CONVERTED` | WARNING | Included mappings are kept as includes, not converted |
| `INCLUDE_SUBSTITUTIONS_DROPPED` | WARNING | An include substitutes several stores; the protocol include carries one substitution, so only the first is kept |
| `INLINE_EMBEDDED`, `OTHERWISE_AS_ASSOCIATION`, `ENUMERATION_ENTRIES_REDUCED`, `ENUMERATION_EMPTY_SOURCE` | INFO | Informational; the enumeration rules are in §3 |
| `EXTENDS_PARENT_UNCONVERTED` | ERROR | The class mapping this one extends is not converted |
| `UNSUPPORTED_DYNA_FUNCTION`, `UNSUPPORTED_LITERAL`, `UNSUPPORTED_ELEMENT`, `UNSUPPORTED_NESTED_JOIN`, `UNRESOLVED_COLUMN`, `JOIN_NOT_APPLICABLE` | ERROR | Expression cannot be translated |
| `NON_AGGREGATED_PROPERTY`, `ASSOCIATION_COLUMN_NOT_GROUPED` | ERROR | Invalid `~groupBy` combination |
| `FUNCTION_NAME_COLLISION` | ERROR | Two sets would share one relation function name (set ids that differ only in characters not valid in a function name, or a default-id set and an explicit id equal to its class name). The first set in declaration order keeps the name; each later set is not converted and the message names both set ids and the function path |
| `COLUMN_NAME_COLLISION` | ERROR | A computed `~distinct` property or view column would reuse the name of an existing column |
| `UNSUPPORTED_SEMI_STRUCTURED`, `UNSUPPORTED_SET_TYPE`, `UNSUPPORTED_OTHERWISE`, `UNSUPPORTED_NESTED_OTHERWISE`, `UNSUPPORTED_INLINE_WITH_DISTINCT`, `UNSUPPORTED_PROPERTY_MAPPING`, `UNSUPPORTED_RELATION`, `UNSUPPORTED_VIEW_COLUMN`, `UNMAPPED_OUTPUT`, `OPERATION_LEAF_UNCONVERTED`, `TYPE_MISMATCH` | ERROR | Not converted (semi-structured mappings, AggregationAware and merge sets, incompatible types, other unsupported input; see the message) |

## 5. Tests

Every converter test runs in the CI build. `core_relational/relational/tests/transform/toRelationMapping/`:

- `r2rModel.pure`, `r2rClassicMappings.pure`: database `R2RDB` (all tables prefixed `R2R_`), the model, and one
  classic mapping per feature category. Both files contain grammar only, so the Java tests read them too.
- `r2rSetup.pure`: `r2rSetupStatements()`, the SQL that creates and fills the tables. The Pure setup executes it
  and the Java result-comparison tests hand the same statements to H2.
- `r2rClassicTests.pure`: the expected results of each category on the classic mapping (`test.AlloyOnly`).
- `r2rConversionTests.pure`: the diagnostics of every category, strict and lenient.
- `r2rProtocolTests.pure`: structural and JSON assertions on the protocol, and that an unconverted set or property
  is absent and reported.

Test tiers:

- **Pure, in the module's own build** (`Test_Pure_Relational`): the diagnostics and protocol tests.
- **Pure, with the engine** (`Test_Relational_UsingPureClientTestSuite`, package
  `meta::relational::tests::transform::toRelationMapping`): the classic-mapping result tests.
- **Java, in `legend-engine-xt-relationalStore-http-api`**:
  - `TestRelationalToRelationMappingApi`: for every category the endpoint runs on the engine-compiled classic
    mapping, and the test requires that `elements`, `diagnostics` and `unconvertedSetIds` equal the JSON golden in
    `src/test/resources/r2rGoldens/` (`JsonUnit`), that the original model and the returned elements compile
    together with the engine's compiler, that no set is left unconverted, and that the converter gives the same
    protocol on the legend-pure-compiled mapping as on the engine-compiled one. It also covers an unknown mapping,
    strict against lenient, and a model that does not compile. Goldens change only when a run sets
    `-DargLine=-Dlegend.r2r.golden.update=<golden directory>`.
  - `TestRelationalToRelationMappingResults`: for every query in `r2rComparisonQueries.json` the test converts the
    classic mapping through the endpoint, merges the returned elements into the model, compiles it, generates plans
    for the classic and the converted mapping, runs both on H2 and requires identical rows.

## 6. Not converted

- Semi-structured property mappings and DynaFunctions (`extractFromSemiStructured`, array lambdas).
- Joins inside expressions in `~groupBy` / `~distinct` class mappings, and joins inside an expression
  that read no column: the property is not mapped.
- Embedded blocks inside another embedded block: not mapped (`EMBEDDED_NESTED_BLOCK`).
- AggregationAware and merge operation sets.
- Aggregates over a join chain.
- Mapping includes: convert each included mapping separately.
- Mapping `testSuites` are not part of the output; carry them over from the original mapping.

Known differences from `Relational`, neither covered by a test:

- A classic `(INNER)` middle hop followed by a trailing non-INNER hop drops the source row in `Relational`; the
  converted mapping keeps the row with a null.
- Two to-many class properties read in one `project` multiply the rows with `modelJoin`, where `Relational` aligns
  the rows of the shared leading join.

## 7. Engine behaviour the converter works around

- A relation `project` or `extend` whose expression is a bare column (`name: x | $x.NAME`) loses its
  new name when a `distinct()` follows it: the generated SQL selects `NAME as NAME`. Under
  `~distinct` the converter therefore keeps column names for passthrough properties and only extends
  computed ones.
- `rename` drops the column's multiplicity in the Relation type (a `NOT NULL` column becomes
  `[0..1]`), so renames are written as `extend(~[new: x | $x.OLD])->select(...)`.
- A relation accessor on a view with computed columns does not compile in legend-pure ("DATATYPE not
  supported yet"), which is why views are always inlined.
- `groupBy` with no aggregates is not supported; it is written as
  `select(~[keys])->distinct()`.
- An inherited `navigationJoin` chain of two or more hops (and a `filterJoin`) is evaluated on the relation of the
  class mapping that declares it and joined back to the queried row on that class mapping's primary key, so a row of
  the extending class mapping that the declaring one's relation does not contain gets no value, where a `Relational`
  `extends` evaluates the join on the queried row. The converter keeps such properties inherited. It differs from
  `Relational` only when a child's `~filter` selects rows outside the declaring class mapping's rows, and for rows a
  `subType` query reads from outside the declaring set.
