# avaje-jsonb spike

This spike evaluates whether avaje-jsonb can replace Jackson for IIIF JSON binding while reducing native-image reflection metadata and keeping model classes free of serialization code.

## Decisions

- Keep Jackson as the production/default JSON implementation during the spike.
- Keep avaje-jsonb runtime optional and isolated in `info.freelibrary.iiif.presentation.v3.jsonb`.
- Use Jackson only as a temporary bridge for types not yet ported; bridge-based results are for correctness, not performance measurements.
- Compare JSON as trees so formatting and object-property order do not affect results.
- Keep changes on `jackson-rewrite`; do not change `develop`.

## Resuming (read this first in a new session)

### Working rules

- Work only on `jackson-rewrite`. `develop` is the reference for the original Jackson behaviour (`git diff develop` shows the spike so far); never modify, commit to, or check out changes onto `develop`.
- Work in small stages. Each stage ends with `mvnd -B verify -Dgpg.skip` passing, this file updated (checklist, findings), and a commit on `jackson-rewrite` — but only commit when the user asks. Add `--trailer "Co-authored-by: Junie <junie@jetbrains.com>"` to Junie commits.
- Don't switch sessions, models or API keys in the middle of a stage; switch between stages, after a commit.

### Build environment

- Maven is `mvnd` (the user's `mvn` is an alias for it). Use `mvnd`, not `mvn`, in non-interactive shells.
- Spike tests only: `mvnd test -Dtest='info.freelibrary.iiif.presentation.v3.jsonb.*Test'`.
- Full check: `mvnd -B verify -Dgpg.skip` (all tests plus Checkstyle and PMD; both fail the build).

### Code style and static-analysis constraints

- Parameters use an `a` prefix (`aReader`, `aValue`), instance fields a `my` prefix (`myUseURIs`), constants `UPPER_SNAKE_CASE`, exceptions in catch blocks are named `details`.
- Every class, method, constructor and field (including private ones and tests) has Javadoc; document thrown runtime exceptions with `@throws`.
- Checkstyle rejects repeated string literals, also in tests: pull them into `private static final` constants.
- PMD enforces complexity limits and the "God Class" rule. That's why `TargetAdapter` delegates reading to its inner `TargetFields` class and source-type selection to `TargetSources`, and why `PartOfAdapter` has separate `readReference`/`readEmbedded` methods. Split new adapters the same way rather than adding `@SuppressWarnings`.
- PMD also flags a field and a method with the same name (hence `STANDARD_JSONB`/`URI_LINKS_JSONB` in `IIIFJsonb`).

### File map

Main code, `src/main/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `IIIFJsonb` — builds and holds the two `Jsonb` instances (`standard()`, `uriLinks()`) and registers the spike adapters; the entry point for spike code and tests.
- `JacksonBridgeAdapter` — temporary bridge for types not yet ported. Reads by streaming avaje tokens into a Jackson tree (`readTree(JsonReader)`) and binding it (`treeToValue`); writes through cached Jackson `ObjectWriter`s via `writeRaw(...)`, optionally without `@context` (`ContextFilterProvider`) and with `JSON.URI_LINKS`. Avoids `JSON.copy()`.
- `PartOfAdapter` — `partOf` as URI string, `{id, type}` reference, or embedded resource (bridged by `type`, written without `@context`). Mirrors `utils/json/PartOfSerializer` and `PartOfDeserializer`.
- `TargetAdapter` (with inner `TargetFields`) — annotation `target` as URI string or object (`SpecificResource` with `source`/`selector`/`styleClass`, `Canvas` with `partOf` as one object or an array). Mirrors `utils/json/AnnotationTargetSerializer` and `AnnotationTargetDeserializer`.
- `TargetSources` — picks the content class for a `SpecificResource` `source` by its `type`.

Tests, `src/test/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `CookbookFragmentTest` — walks every `src/test/resources/cookbook/**.json`, extracts every `target` and `partOf` value, round-trips it through avaje, asserts parity with Jackson's round trip, and reports fidelity differences against the original (by file and JSON path).
- `PartOfAdapterTest`, `TargetAdapterTest` — focused edge cases (reference/URI-link/embedded/missing-type `partOf`; string, `SpecificResource` and `Canvas`-with-`partOf` targets).

Other touched files: `pom.xml` (optional `io.avaje:avaje-jsonb` dependency with a version property; no annotation processor configured yet — note the `native` profile overrides `annotationProcessorPaths`, so the generator must be added there too).

### Done: motivation-dispatched annotation adapters

- `AnnotationAdapter` reads the `target` through `TargetAdapter`, collects the other fields as trees, then `AnnotationFactory` resolves the motivation and populates the object. `AnnotationClasses` maps each purpose to its class. `AnnotationBodies` binds bodies by type, `AnnotationWriter` writes fields in Jackson's order.
- Findings: `JsonWriter.rawValue` corrupts non-ASCII text, so `JacksonBridgeAdapter.writeRaw` now writes the bridged tree through the typed avaje writer (`writeTree`). The round trip was lossy until that fix.
- Jackson drops `TimeMode` values it does not know (for example `trim-start`), and the avaje adapter does the same. Jackson's `ACCEPT_SINGLE_VALUE_AS_ARRAY` leniency is kept where the spike reads arrays.
- The next stage is generated adapters for the plain model beans (below). The annotation adapter still bridges `label`, `stylesheet`, `seeAlso` and `textGranularity` through Jackson.

### Next step (historical notes, now done)

- Goal: an avaje adapter for annotations that picks the class from `motivation` (painting, supplementing, other `WebAnnotation`s) and reads straight from the stream, without the tree-then-`convertValue` round trip the Jackson code uses.
- Copy behaviour from the Jackson classes in `src/main/java/info/freelibrary/iiif/presentation/v3/utils/json/`: `AnnotationDeserializer`, `CanvasAnnotationDeserializer`, `WebAnnotationDeserializer` (reading) and `PaintingAnnotationSerializer`, `SupplementingAnnotationSerializer`, `WebAnnotationSerializer` (writing). Reuse `TargetAdapter` for `target`; bridge `body` and other unported types through `JacksonBridgeAdapter`.
- Test it like the existing stage: extend `CookbookFragmentTest` (or add a sibling) to extract every annotation from the cookbook fixtures, round-trip it through avaje, assert parity with Jackson and report fidelity; add a focused `*AdapterTest` for each motivation plus an unknown/missing motivation.
- Expect to split the adapter (PMD) the way `TargetAdapter` is split.

## Scope and status

- [x] Add avaje-jsonb 3.16 as an optional dependency.
- [x] Add a JSONB facade and a temporary Jackson bridge.
- [x] Implement `PartOf` and `Target` adapters, including URI links and context-free embedded `partOf` resources.
- [x] Add cookbook fragment parity/fidelity tests and representative edge-case tests (all 9 pass; run with `mvnd test -Dtest='info.freelibrary.iiif.presentation.v3.jsonb.*Test'`). Full `mvnd verify` (1,403 tests, Checkstyle, PMD) passes.
- [x] Add motivation-dispatched annotation adapters (`AnnotationAdapter`; parity with Jackson for every cookbook annotation, checked by `CookbookAnnotationTest`). Full `mvnd -B verify -Dgpg.skip` passes: 1,411 tests, 0 Checkstyle violations.
- [ ] Add generated adapters for ordinary model beans using `@Json.Import`/mix-ins.
- [ ] Run selected whole-cookbook round trips.
- [ ] Benchmark on the JVM and native-image builds; compare native reflection metadata and binary size.

## Known compatibility questions

- `Target` serialization currently emits type `Canvas` for both manifest and canvas targets.
- `Target` deserialization handles `partOf` as either one object or an array.
- Embedded `PartOf` resources must omit `@context`; reference serialization depends on the per-call `JSON.URI_LINKS` attribute (string value `IIIF_URI_REFS`). avaje has no per-call attributes, so `IIIFJsonb` holds two `Jsonb` instances instead: `standard()` and `uriLinks()`.
- A bare `partOf` URI has no type, but the current `PartOf` model requires an ID and type for object-form references; the spike preserves it as a URI string and cannot convert it to object form without a type.
- Whole-manifest tests require many model adapters, so the first tests should isolate `target` and `partOf` fragments.

## Findings and gaps

- Bare URI-form `partOf` values do not carry the resource type required by the existing model; the adapter preserves them as strings, but object-form serialization cannot be lossless without a model/API change.
- avaje `JsonReader.readRaw()` fails (`StringIndexOutOfBoundsException`/`JsonEofException`) when the value is the whole input, e.g. a top-level fragment. The bridge now streams avaje tokens into a Jackson tree (`JacksonBridgeAdapter.readTree(JsonReader)`) instead of using `readRaw()`.
- Adapters must call `currentToken()` before inspecting a top-level value; it advances the reader to the first token.
- Cookbook fragment parity with Jackson holds for every `target` and `partOf` fragment. Four fragments differ from the original cookbook JSON, the same way Jackson's round trip does:
  - `0045-css` targets: `FragmentSelector` adds a default `conformsTo`.
  - `0309-annotation-collection` embedded `partOf`: URI-string `first`/`last` become `{id, type: AnnotationPage}` objects.
  These are existing model behaviours, not adapter gaps; decide later whether to preserve the original form.