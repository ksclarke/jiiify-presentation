# avaje-jsonb spike

This spike evaluates whether avaje-jsonb can replace Jackson for IIIF JSON binding while reducing native-image reflection metadata and keeping model classes free of serialization code.

## Decisions

- Keep Jackson as the production/default JSON implementation during the spike.
- Keep avaje-jsonb runtime optional and isolated in `info.freelibrary.iiif.presentation.v3.jsonb`.
- The avaje code (`jsonb` package) doesn't use Jackson at all; `JacksonFreeTest` enforces this. Jackson remains only as the default implementation and as the parity baseline in the tests. (The temporary Jackson bridge used in earlier stages has been removed; mentions of it in the Done sections below are historical.)
- Compare JSON as trees so formatting and object-property order do not affect results.
- Delete `utils/JSON` and `utils/json` in the next phase, move Jackson to `test` scope, and use `IIIFJsonb.standard()` / `IIIFJsonb.uriLinks()` as the public entry point.
- Use a fidelity-only test baseline: cookbook sweeps assert `JsonEquivalence.equivalent(original, avajeOutput)` and fail on differences.
- Replace `jackson-dataformat-csv` with a hand-written RFC 4180 parser.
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
- Fidelity-only baseline: Cookbook sweeps assert `JsonEquivalence.equivalent(original, avajeOutput)` and fail on differences. The Jackson parity blocks are removed from the cookbook tests in the next phase.

### Jackson removal decisions

- **Public API:** `utils/JSON` and `utils/json` are deleted. `IIIFJsonb` becomes the only entry point for JSON in `src/main`.
- **CSV:** `jackson-dataformat-csv` is replaced by a hand-written RFC 4180 parser in `utils/csv/CsvParser`.
- **Model:** All Jackson annotations and imports are removed from the model classes. Private constructors used only by Jackson are removed if no longer needed.
- **Dependencies:** Jackson moves to `test` scope. `jackson-annotations`, `jackson-datatype-jdk8` and `jackson-dataformat-csv` are removed.

### Code style and static-analysis constraints

- Parameters use an `a` prefix (`aReader`, `aValue`), instance fields a `my` prefix (`myUseURIs`), constants `UPPER_SNAKE_CASE`, exceptions in catch blocks are named `details`.
- Every class, method, constructor and field (including private ones and tests) has Javadoc; document thrown runtime exceptions with `@throws`.
- Checkstyle rejects repeated string literals, also in tests: pull them into `private static final` constants.
- PMD enforces complexity limits and the "God Class" rule. That's why `TargetAdapter` delegates reading to its inner `TargetFields` class and source-type selection to `TargetSources`, and why `PartOfAdapter` has separate `readReference`/`readEmbedded` methods. Split new adapters the same way rather than adding `@SuppressWarnings`. The only PMD suppressions in the spike are `TOO_MANY_METHODS` and `CYCLOMATIC_COMPLEXITY` on `JsonTree`. The only model changes from `develop` are `AbstractCanvas` becoming public and the additive `OtherContent(String)`/`toJSON()` methods.
- PMD also flags a field and a method with the same name (hence `STANDARD_JSONB`/`URI_LINKS_JSONB` in `IIIFJsonb`).

### File map

Main code, `src/main/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `IIIFJsonb` — builds and holds the two `Jsonb` instances (`standard()`, `uriLinks()`) and registers the spike adapters; the entry point for spike code and tests.
- `JsonTree` — the Jackson-free JSON tree that the tree-first readers use in place of Jackson's `JsonNode`. It has the subset of `JsonNode` behaviour the adapters need (`get`, `path`, `has`, `fields`, `asText`, `asInt`, `asDouble` and so on, with Jackson's semantics). Integral numbers are kept exact, other numbers are stored as doubles, and `toString()` gives compact JSON.
- `JsonTrees` — streams avaje tokens into a `JsonTree` (`read`), parses text (`parse`), and writes a tree with the typed avaje writer methods (`write`). Null values are always written, so unknown content keeps its nulls, as Jackson's `OtherContent` output does. `bind(jsonb, class, tree)` hands an already-built subtree to a registered adapter through a `TreeReader`; `read` returns a `TreeReader`'s current subtree as it is, so a tree-first adapter called that way never copies or re-parses it.
- `TreeReader` / `TreeCursor` — an avaje `JsonReader` over a `JsonTree` (the cursor holds the position: current value plus a stack of open objects and arrays). Streaming adapters (annotations, targets, link properties, I18n) read from it exactly as from text; a null check consumes the null, and a value of the wrong kind is a `JsonDataException`, as with avaje's own reader.
- `PartOfAdapter` — `partOf` as URI string, `{id, type}` reference, or embedded resource. Embedded resources are read by IIIF type through a type-to-class map (no `Class.forName`) and written without `@context` by `ManifestWriter.writeEmbedded`/`CollectionWriter.writeEmbedded`; the other embeddable types use their own adapters. Mirrors `utils/json/PartOfSerializer` and `PartOfDeserializer`.
- `AnnotationCollectionAdapter` — annotation collections (`first`/`last` pages as a URI string under URI links, otherwise nested pages; `total` written only when greater than one). Registered with the collections.
- `TargetAdapter` (with inner `TargetFields`) — annotation `target` as URI string or object (`SpecificResource` with `source`/`selector`/`styleClass`, `Canvas` with `partOf` as one object or an array). Mirrors `utils/json/AnnotationTargetSerializer` and `AnnotationTargetDeserializer`.
- `TargetSources` — picks the content class for a `SpecificResource` `source` by its `type`.
- `SelectorAdapter` — dispatches selectors by `type` and writes them in Jackson's field order. `SelectorReader` holds the per-type readers (`FragmentSelector` conformance check, `ImageApiSelector`, `PointSelector`, `SvgSelector`) split out to keep the adapter under PMD's God Class limit.
- `StylesheetAdapter` — painting stylesheet as a URI string or `{type: CssStylesheet, value}`.
- `TextGranularityAdapter` — text granularity as its label string.
- `ContentResources` — reads and writes content resources. `TextualBody` is handled natively (`id`, `type`, `value`, `language`, `format`, `purpose`, with empty `id` and `value` omitted); `OtherContent` is read and written through its JSON text (`new OtherContent(String)`, `toJSON()`); `SpecificResource` bodies go through the registered `Target` adapter; the six content classes and `CanvasContent` go to `ContentResourceFactory`/`ContentResourceWriter`. Any other class is rejected with `IllegalArgumentException`.
- `ContentResourceAdapter<T>` — avaje adapter registered for each of `ImageContent`, `VideoContent`, `SoundContent`, `TextContent`, `DatasetContent` and `ModelContent`; delegates to `ContentResources`.
- `ContentResourceFactory` — builds the six content classes through their public constructors and setters, dispatched by class and `type` (`classOf`). Unknown behaviours are rejected.
- `ContentResourceWriter` — writes the six content classes in Jackson's field order, with `TextContent` written as a bare string when it has only an ID (as `TextContentSerializer` does).
- `CanvasAdapter<T>` — `Canvas`, `PlaceholderCanvas` and `AccompanyingCanvas` through their public constructors and setters. Reads and writes the annotation pages through `AnnotationPageAdapter`; the placeholder and accompanying canvases are handled only for `Canvas`.
- `ContentLinks` — reads homepage, seeAlso, rendering, partOf, metadata and thumbnail values for content resources.
- `ContentBridged` — reads providers, services and annotation pages for content resources through their adapters. The name is historical: none of these go through Jackson any more.
- `ProviderAdapter` — provider (`id`, `type` must be `Agent`, `label`, `homepage`, `logo`, `seeAlso`) through the public `Provider` constructor and setters. Homepage, logo and seeAlso accept a single object or an array. Writes in Jackson's order and omits empty lists.
- `ServiceAdapter` — services. Image services (`ImageService2`/`ImageService3`, by profile) are built natively from a tree through the public model API, with nested services built the same way. Every other service goes through `OtherServiceReader`. Exposes a static `fromTree` used by `ContentBridged`.
- `OtherServiceReader` — non-image services (auth cookie login, clickthrough, external and kiosk; auth token; physical dimensions; GeoJSON; `OtherService2`/`OtherService3`; bare string). Dispatches on profile and `@context` as `ServiceDeserializer` does, using the public constructors and setters. Nested `service` arrays are read recursively.
- `OtherServiceWriter` — writes non-image services in Jackson's field order, dispatching on the public concrete classes. Cookie services always write their nested `service` array, as Jackson does.
- `ServiceWriter` — writes services in Jackson's order: image services natively (tiles, sizes, formats, qualities, protocol, nested services), other services through `OtherServiceWriter`.
- `AnnotationPageAdapter` — annotation pages (`id`, `type`, `@context`, shared fields, `items`, `next`, `prev`). Reads the page as a tree, builds each item through the registered `Annotation` adapter, and writes `next`/`prev` as nested pages or as ID strings with URI links. Used by `ContentBridged` and `ContentResourceWriter`.
- `CollectionAdapter` — thin entry point for root collections. `CollectionReader` builds a collection from its tree through the public `Collection` constructor and setters; `CollectionWriter` writes it in Jackson's order. Items are built from a stand-in manifest or collection (see the collection section).

Tests, `src/test/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `CookbookRoundTripTest` — every cookbook root document (Manifest, Collection, AnnotationPage, Annotation) round-tripped by its type, with exact per-type counts and parity against Jackson. Known deviations (guessed formats, UTC `navDate`) are normalised; the trailing-space fixture is reported only.
- `CookbookFragmentTest` — walks every `src/test/resources/cookbook/**.json`, extracts every `target` and `partOf` value, round-trips it through avaje, asserts parity with Jackson's round trip, and reports fidelity differences against the original (by file and JSON path).
- `CookbookCollectionTest` — every root `Collection` in the cookbook (exactly 5, asserted), parity with Jackson. `CollectionAdapterTest` covers a minimal collection, a single string context, mixed manifest and sub-collection items with a thumbnail and navigation date, and the missing-label and unknown-item rejections.
- `PartOfAdapterTest`, `TargetAdapterTest` — focused edge cases (reference/URI-link/embedded/missing-type `partOf`; string, `SpecificResource` and `Canvas`-with-`partOf` targets).
- `JsonTreeTest` — `JsonTree`/`JsonTrees` text and writer round trips (non-ASCII text, escapes, large integers, nulls), number normalisation, and the missing/null accessor semantics.
- `JsonEquivalenceTest` — tests the known equivalences used by cookbook fixture comparisons (single value vs. one-element array, string references, default media-fragment `conformsTo`).
- `JacksonFreeTest` — fails if any source file in the `jsonb` package imports `com.fasterxml`, `utils.JSON` or `utils.json`.
- `TreeReaderTest` — a tree walk gives the same tokens and values as avaje's text reader, `JsonTrees.read` returns the same subtree without copying, null checks consume nulls, a wrong kind is rejected, and binding an annotation from a tree matches binding it from text.
- `JsonEquivalence` — compares JSON trees while allowing known equivalent forms (single values vs. one-element arrays under `language`, `@context` and `motivation`; string references under `first`/`last`; default `conformsTo` on `FragmentSelector`).

Link-property code: `HomepageAdapter`, `SeeAlsoAdapter`, `RenderingAdapter` (public model API only), `LinkFieldsCodec` (reads/writes the six shared fields), `LinkFields` (record carrying them), `MediaTypeAdapter`, `LenientStringListAdapter`. Tests: `LinkPropertyAdapterTest`, `CookbookLinkPropertyTest`.

Other touched files: `pom.xml` (optional `io.avaje:avaje-jsonb` dependency with a version property only; no annotation processor, since no adapters are generated). If a later stage adds `avaje-jsonb-generator`, it must go in both `default-compile` and the `native` profile, which overrides `annotationProcessorPaths`.

### Done: hand-written I18n and label/value adapters (public API only)

- `I18nCodec` reads and writes the `lang -> [values]` object. Languages whose value isn't an array are skipped, as Jackson does. An empty list is written as `null` when nested in an object.
- `I18nAdapter<T>` covers `Label`, `Summary` and `Value` through their public `List<I18n>` constructors and `getI18ns()`. `Label` strips HTML in its constructor, as `LabelDeserializer` does, and `Summary` and `Value` keep it.
- `LabelValueAdapter<T>` covers `Metadata` and `RequiredStatement` through their public `(Label, Value)` constructors. A missing label or value throws `IllegalArgumentException`, because the constructors reject nulls.
- `AnnotationFactory` and `AnnotationWriter` use `I18nCodec` instead of the Jackson bridge, so `Label` no longer goes through Jackson anywhere in the spike.
- Finding: avaje writes a root-level `null` as an empty document, whereas Jackson writes the text `null`. Nested nulls, written after a field name, are correct. The cookbook has no root-level empty labels, so this doesn't affect parity. Recorded as a known deviation for root-level calls only.
- Tests: `I18nAdapterTest` (multi-language labels, HTML stripping on label but not summary, non-array language skipped, metadata round trip, required statement without value rejected) and `CookbookI18nTest` (every `label`, `summary`, `value`, `metadata` and `requiredStatement` in the cookbook, parity with Jackson).

### Done: motivation-dispatched annotation adapters

- `AnnotationAdapter` reads the `target` through `TargetAdapter`, collects the other fields as trees, then `AnnotationFactory` resolves the motivation and populates the object. `AnnotationClasses` maps each purpose to its class. `AnnotationBodies` binds bodies by type, `AnnotationWriter` writes fields in Jackson's order.
- Findings: `JsonWriter.rawValue` corrupts non-ASCII text, so `JacksonBridgeAdapter.writeRaw` now writes the bridged tree through the typed avaje writer (`writeTree`). The round trip was lossy until that fix.
- Jackson drops `TimeMode` values it does not know (for example `trim-start`), and the avaje adapter does the same. Jackson's `ACCEPT_SINGLE_VALUE_AS_ARRAY` leniency is kept where the spike reads arrays.
- `label` is now read and written through `I18nCodec`. The remaining bridged parts of the annotation adapter are the body (content resources) and the selectors read from annotation trees; see the next stage below.

### Done: selector, stylesheet and text granularity adapters

- `SelectorAdapter` (with `SelectorReader`) covers audio, visual, fragment, image API, point and SVG selectors. Unknown or missing `type` gives `null`, as `SelectorDeserializer` does. A fragment `conformsTo` must be the media fragment URI or absent; a point needs a time or both X and Y, otherwise `IllegalArgumentException`.
- `StylesheetAdapter` reads a URI string or a `{type, value}` object and writes them back in the same form. A blank stylesheet is rejected.
- `TextGranularityAdapter` reads and writes the label string.
- `TargetAdapter` writes its `selector` through `SelectorAdapter`, and `AnnotationWriter` writes stylesheet, text granularity and `seeAlso` through the registered adapters from the `Jsonb` instance. `AnnotationAdapter` passes that instance in, so `AnnotationWriter` no longer takes the URI-links flag.
- Still bridged: target and annotation selectors are read from trees (`JacksonBridgeAdapter.readTree`, then `treeToValue` in `TargetFields`), and the annotation body and target `source` are still written through the bridge.
- Tests: `SelectorAdapterTest` (point, image API and fragment round trips against Jackson, unknown fragment `conformsTo` rejected, incomplete point rejected). Cookbook parity for selectors, stylesheets and text granularity comes from `CookbookAnnotationTest` and `CookbookFragmentTest`, which read every annotation and target in the fixtures.
- Findings: `PointSelector` can have a null `Optional` field, so the writer guards for it. The model's `getSeconds()` returns `Optional<Float>`.

### Done: content resources, textual bodies and selector reads from the stream

- `ContentResources` handles `TextualBody` natively, with the same `id` / `type` / `value` / `language` / `format` / `purpose` fields and order as Jackson. Unknown purposes are rejected. `OtherContent` is written from its stored JSON, so unknown bodies survive a round trip unchanged. Other resource types went through the bridge at this stage; the next section ports the six content classes.
- `AnnotationBodies` and `TargetSources` read content through `ContentResources.fromTree`. `AnnotationWriter` and the target `source` write through `ContentResources.write`.
- `TargetAdapter` reads its `selector` straight from the stream with `SelectorAdapter`, and no longer converts it from a tree. Its `useURIs` flag was unused, so it was removed (the constructor is now `TargetAdapter(Jsonb)`).
- `AnnotationFactory` builds the text granularity directly and reads the painting stylesheet with the new `StylesheetAdapter.fromTree`. The `seeAlso` values are read through the registered `SeeAlso` adapter from the `Jsonb` instance.
- `MediaTypeAdapter.parse` holds the extension-guessing logic, which `ContentResources` reuses for `format`.
- Tests: `TextualBodyAdapterTest` (round trip against Jackson, `id` omitted when absent, unknown purpose rejected, unknown body type kept as its JSON).
- Superseded by the next section: the six content classes are now native. Still bridged: `Canvas`, the `PartOf` embedded resource, and the `seeAlso` tree conversion inside `AnnotationFactory` (which still goes through the tree, not the stream).

### Done: image, video, sound, text, dataset and model content resources

- `ContentResourceFactory` builds each content class through its public constructor (`new ImageContent(id)`, and so on), then applies format, languages, width and height (`ImageContent`, `VideoContent`), and duration (`VideoContent`, `SoundContent`). Behaviours are read with `ResourceBehavior.fromLabel`, and an unknown one is rejected.
- Shared fields are read by `ContentLinks` (homepage, seeAlso, rendering, partOf, metadata, thumbnail) and by `ContentResourceFactory` itself (label, summary, rights, required statement, behaviour).
- `ContentBridged` still reads `provider`, `service` and `annotations` through Jackson. `Canvas` still goes through the bridge too.
- `ContentResourceWriter` writes the same fields in Jackson's order. Dimensions and duration are written only when positive (Jackson's `NON_DEFAULT`), and a single language is written as a string except for `TextContent`, which always writes an array, as `TextContentSerializer` does.
- Findings:
  - The public constructor guesses a media type from the identifier's extension (for example `.png` becomes `image/png`). `ContentResourceFactory` calls `clearFormat()` when the JSON has no `format` to match Jackson's behaviour.
  - Jackson drops a language array on an `Image` body entirely, while avaje keeps it. avaje's output is the correct one and is the behaviour the adapter keeps.
  - `TextContent` with only an ID and type `Text` equals `new TextContent(id)`, so Jackson writes it as a bare string. `ContentResourceAdapterTest` expects the same.
- Tests: `ContentResourceAdapterTest` (image with service, video dimensions and duration, single and multiple languages, bare text, unknown body type kept) and `CookbookContentTest` (every content body, source, thumbnail and logo in the cookbook, parity with Jackson, one allowed deviation).

### Done: provider adapter (public API only)

- `ProviderAdapter` reads `id`, `label`, `homepage`, `logo` and `seeAlso` (single object or array) from the stream and builds the provider with the public `Provider(id, label)` constructor, then `setHomepages`, `setLogos` and `setSeeAlsoRefs`. Unknown fields are skipped.
- A provider `type` other than `Agent` is rejected, and a missing label throws `IllegalArgumentException`, because the public constructor requires one.
- `ContentBridged` reads providers through the registered adapter, and `ContentResourceWriter` writes them through the same adapter, so providers no longer use the Jackson bridge.
- Finding: a logo whose identifier ends in `.png` gains a guessed `format` (`image/png`), the same constructor behaviour as content logos. `CookbookProviderTest` allows only that field and fails on anything else. `0234-provider` is the one cookbook fixture that shows it.
- Tests: `ProviderAdapterTest` (full provider round trip, single logo object, empty lists omitted, wrong type rejected, missing label rejected) and `CookbookProviderTest` (every `provider` in the cookbook, parity with Jackson, one allowed deviation).

### Done: non-image service adapter (public API only)

- `OtherServiceReader` and `OtherServiceWriter` replace the Jackson bridge for every service that isn't an image service. The model is unchanged: the writer reads each concrete public class (login, clickthrough, external and kiosk cookie services, token, physical dimensions, GeoJSON, `OtherService2`/`OtherService3`) through its own public getters, because the package-private base classes can't be named from `jsonb`.
- Cookie services, physical dimensions and GeoJSON services also read and write their nested `service` arrays. Login and clickthrough require a label (`IllegalArgumentException` otherwise), and physical dimensions require a scale and units.
- The writer's `write` method is split into `writeCookie` and small per-type helpers to keep PMD's complexity rule satisfied.
- Tests: `OtherServiceAdapterTest` (login with a nested token service, clickthrough, external, kiosk, token, physical dimensions, GeoJSON, `OtherService2` with format, `OtherService3`, and a rejected login without a label). Every case is checked for tree parity with Jackson.
- Still bridged: no service types. A `format` on an other service is read with the lenient `MediaTypeAdapter.parse`; Jackson's `MediaType.fromString(...).get()` would fail on an unknown type. This deviation is not yet covered by a test, so treat it as unverified.

### Done: image service adapter (public API only)

- `ServiceAdapter` reads a service as a tree, then builds an `ImageService3` or `ImageService2` from its first profile, with the public constructors and setters. `ServiceWriter` writes it in Jackson's order: id (or `@id` for version 2), type, profile, extra formats and qualities, protocol, tiles, height, width, sizes, then nested services. Unknown formats and qualities are skipped, as Jackson does. Zero dimensions are omitted.
- Nested services are built from their trees through `ServiceAdapter.fromTree`, not through a nested avaje reader. The first version nested avaje parses inside `ProviderAdapter` and failed the provider round trip; reading services from trees removed that.
- Other services (auth, login, and so on) are handled by `OtherServiceReader` and `OtherServiceWriter` (see the next section).
- `ContentBridged` reads services through `fromTree`, and `ContentResourceWriter` writes them through the registered adapter.
- Tests: `ServiceAdapterTest` (level 0 and level 1 round trips, version 2 keys, nested service kept, missing ID rejected, profile read) and `CookbookServiceTest` (every `service` in the cookbook, parity with Jackson).

### Done: annotation page adapter

- `AnnotationPageAdapter` reads an annotation page as a tree, builds each item through the registered `Annotation` adapter, and applies the shared fields (label, summary, links and so on) through `ContentResourceFactory.applyShared`. Writes `@context` when the page has the presentation context, then `id`, `type`, the shared fields through `ContentResourceWriter.writeShared`, `items`, and `next`/`prev`. Empty `items` are omitted.
- `next` and `prev` are written as nested pages, or as ID strings when URI links are requested (`IIIFJsonb.uriLinks()`).
- Finding: reading the `items` array straight from the page's stream failed (end of input) when an annotation body carried a `label`. The root cause inside the streaming path was not isolated; reading the page as a tree first removed the failure, so the page adapter now follows the same tree-based pattern as services.
- Deviation: a page with no ID is rejected with `IllegalArgumentException`, because the public constructor requires one. Jackson accepts it.
- Still bridged inside `ContentBridged`: `Canvas` and the non-image services.
- Tests: `AnnotationPageAdapterTest` (painting page parity, external context kept, nested and URI navigation, wrong type rejected, empty items omitted) and `CookbookAnnotationPageTest` (every `AnnotationPage` in the cookbook, parity with Jackson).

### Done: canvas adapter (public API only)

- `CanvasAdapter<T extends AbstractCanvas<T>>` is registered for `Canvas`, `PlaceholderCanvas` and `AccompanyingCanvas`. It reads a canvas as a tree, builds it through its public constructor, and sets width and height (only when both are positive), duration, navigation date and place, the painting pages (`items`), and the annotation pages. Supplementing pages stay separate from other annotation pages, as the model does.
- `Canvas` alone carries the placeholder and accompanying canvases, so those are read and written only for `Canvas` (through `instanceof`).
- Writes in Jackson's order (id, type, height, width, duration, the shared fields, navigation, placeholder and accompanying canvases, `items`, `annotations`). `items` is always written, even when empty, as Jackson does. The navigation place goes through the Jackson bridge, because `NavPlace` is not ported.
- Model change: `AbstractCanvas` is now `public` (it was package-private), so the adapter can reach it. This is a visibility-only change to the model.
- Decision: canvases never write `@context`. Jackson writes none for a canvas round trip, so the adapter matches that. Canvases are not `AbstractContentResource`s, so they stay out of `ContentResourceFactory`.
- Superseded by the next section: `CanvasContent` is now native, and the nested-parse failure that blocked it is fixed.
- Tests: `CanvasAdapterTest` (full canvas parity with painting, supplementing and commenting pages; page split; placeholder and navigation date; wrong behaviour and missing ID rejected; no `@context`) and `CookbookCanvasTest` (every `type: Canvas` in the cookbook, parity with Jackson, with the thumbnail format deviation allowed). Full `mvnd -B verify -Dgpg.skip` passes: 1,468 tests, 0 Checkstyle violations, BUILD SUCCESS.

### Done: nested parses and canvas content

- Root cause of the nested-parse failure: avaje's default `HYBRID_POOL` buffer recycling gives each thread one shared `JsonParser`. A nested `fromJson(String)` inside a streaming adapter therefore reset the outer reader, which surfaced as an end-of-input error. The failure was not in the adapters' logic.
- Fix: `IIIFJsonb` builds both configurations with `BufferRecycleStrategy.LOCK_FREE`, which gives each parse its own parser and keeps recycling. Regression test: `NestedParseTest`.
- `CanvasContent` (annotation bodies, target sources) is now bound natively by `ContentResourceFactory`, with `ContentResourceWriter` writing it, and is read by `ContentResources.fromTree` through the registered content adapter. Canvas-body parity with Jackson is covered by `ContentResourceAdapterTest.testCanvasBodyWithLabelRoundTrip`.
- The content adapter registrations moved into `ContentResourceAdapter.register`, so `IIIFJsonb` stays under PMD's `ExcessiveImports` limit (30).
- Still bridged at that point: the non-image services, the `PartOf` embedded resource, and the `ContentBridged` service and annotation fields. All of these are now native; see the later Done sections.
- Optional follow-up, not started: pages and canvases still read as trees. Streaming them directly is possible now that nested parses are safe, and should be measured in the benchmarks before changing.

### Done: start and manifest adapters (public API only)

- `StartAdapter` streams `id`, `type`, `source` and `selector` (through the registered selector adapter) and builds the start with the public constructors. A start with no ID is rejected.
- `ManifestAdapter` reads a manifest as a tree, as `CanvasAdapter` does. It builds the manifest with its public constructor, then sets contexts (a single string or an array), viewing direction, start, navigation date and place, canvases, placeholder and accompanying canvases, the shared label and links, providers, ranges, manifest-level services and annotation pages. Writes in Jackson's order, with `items` always written.
- A manifest with no ID or no label is rejected with `IllegalArgumentException`, because the public constructor requires a label. Jackson accepts a missing label through its private constructor.
- Still bridged: navigation place, because `NavPlace` is not ported. Ranges go through `RangeAdapter`.
- Shared fields: `ContentResourceFactory.applyLabelAndLinks` and `ContentResourceWriter.writeLabelAndLinks` cover the label, summary, rights, behaviour and links without reading the `service` and `annotations` keys that `applyShared` reads for content resources. `ContentBridged.applyProviders` and `ContentResourceWriter.writeProviders` handle providers.
- Known deviation: the cookbook fixture `0229-behavior-ranges` has a trailing space in its root `id`. The public constructor's ID check rejects it, while Jackson accepts it. `CookbookManifestTest` reports this one fixture and fails on any other rejection.
- Known deviation: the guessed logo and thumbnail `format` (`0234-provider`, and the canvas thumbnails) is allowed in the sweep, the same as the content and provider stages.
- Tests: `ManifestAdapterTest` (minimal manifest parity, single context kept as a string, canvas start and direction, specific resource start, ranges through the bridge, missing label rejected, wrong behaviour rejected) and `CookbookManifestTest` (every root `Manifest` in the cookbook, parity with Jackson).

### Done: range adapter (public API only)

- `RangeAdapter` reads a range as a tree, as `ManifestAdapter` does. Items dispatch on `type`: a nested `Range` recurses, a `Canvas` goes through the canvas adapter, and a `SpecificResource` goes through the target adapter. Any other type is rejected.
- Writes in Jackson's order: id, type, the shared label and links, providers, start, viewing direction, items, supplementary annotations, placeholder and accompanying canvases, navigation date and place.
- Range canvases are written with `CanvasAdapter.writeEmbedded`, which omits `items` when a canvas has no painting pages, as Jackson does for embedded canvases.
- `ManifestReader` and `ManifestWriter` now use `RangeAdapter` (registered in `ManifestAdapter.register`) in place of the Jackson bridge for `structures`.
- Still bridged: navigation place (`NavPlace`).
- Tests: `RangeAdapterTest` (nested ranges, specific resource items, direction and behaviour, range without a label, missing ID, unknown item type, unknown behaviour) and `CookbookRangeTest` (every `structures` entry in the cookbook, parity with Jackson, requiring at least 8 ranges so an empty sweep cannot pass).

### Done: collection adapter (public API only)

- `CollectionAdapter` reads a collection as a tree, as `ManifestAdapter` does, and builds it through the public `Collection(id, label)` constructor. It sets contexts (a single string or an array), viewing direction, navigation date, placeholder and accompanying canvases, the shared label and links, providers, manifest-level services and annotation pages. Writes in Jackson's order, with `items` written only when there are any.
- Collection items have no public constructor that takes an ID and a type. `CollectionReader` builds each item from a stand-in manifest or collection, sets the item's real type, clears the stand-in label, and then sets the item's own label, navigation date, navigation place and thumbnails. This is a model-API friction point, not a behaviour problem; a public `Item(id, type)` constructor would remove the stand-in.
- Items accept only `Manifest` and `Collection` types. Any other item type is rejected.
- Still bridged: navigation place (`NavPlace`), which is read and written through the Jackson bridge, as in the other stages.
- Known deviations, allowed by `CookbookCollectionTest` and not asserted: a guessed `format` on thumbnails and logos (the public constructor guesses it from the ID), and the `NavDate` normalisation. `NavDate` writes every date in UTC, so `+00:00` becomes `Z`. The model keeps this behaviour; the sweep compares instants, not spellings.
- Tests: `CollectionAdapterTest` (minimal and mixed collections against Jackson, single context kept as a string, missing label rejected, unknown item type rejected) and `CookbookCollectionTest` (every root `Collection` in the cookbook, asserted count of 5, parity with Jackson).

### Done: partOf embedded resources and annotation collections (public API only)

- `PartOfAdapter` reads an embedded `partOf` by its IIIF type through a static type-to-class map, replacing the `Class.forName` lookup. An unsupported type is rejected. Embedded manifests and collections are written without `@context` through `ManifestWriter.writeEmbedded` and `CollectionWriter.writeEmbedded`. Canvases, ranges, annotation pages and annotation collections use their own adapters. Any other resource falls back to the Jackson bridge.
- A reference is an object with exactly `id` and `type`. Any other object is an embedded resource, so an embedded resource with a `type` is never mistaken for a reference.
- `AnnotationCollectionAdapter` reads and writes annotation collections as trees, like the other resource adapters. `first` and `last` are written as a URI string under URI links and as nested pages otherwise. `total` is written only when greater than one, as `GreaterThanOneSerializer` does. It is registered with the collections.
- `ManifestWriter` now omits an empty `items` array, matching Jackson's NON_EMPTY inclusion. Previously it always wrote `items`.
- Deviation: an embedded `AnnotationCollection` can't be round-tripped against Jackson in a test, because Jackson's `PartOf` deserializer can't bind a top-level annotation-collection object. The test checks the output shape directly instead.
- Tests: `PartOfAdapterTest` gained embedded manifest (no `@context`, Jackson parity), embedded annotation collection (shape plus URI-link `first`), and unsupported embedded type rejected. The existing embedded-collection test now gives its collection a label, because the public constructor requires one.
- Still bridged: `NavPlace`, and non-image services. The `PartOf` embedded bridge is only a fallback for other resource types.

### Done: navigation place adapter (public API only)

- `NavPlaceAdapter` reads and writes a navigation place (a GeoJSON `FeatureCollection`) as a tree, and `GeoJsonCodec` handles the geometries (point, multi point, line string, multi line string), the feature properties and the bounding boxes. Polygons and other geometry types are rejected, as the model does not support them.
- Canvases, manifests, ranges and collections (including collection items) use `NavPlaceAdapter` in place of the Jackson bridge. `NavPlace` is registered in `ManifestAdapter.register`.
- Features are always written in the order of the feature collection, and each feature omits its ID, geometry and bounding box when they are absent, as Jackson does.
- Deviation: Jackson cannot read a bounding box at all (it would bind a bean), while the adapter reads and writes it as a GeoJSON array of four or six numbers. The tests therefore check boxes against the input rather than against Jackson.
- Deviation: a navigation place with no ID is rejected, because the public constructor requires one. Jackson accepted a null ID.
- Tests: `NavPlaceAdapterTest` (multi-geometry parity, single feature parity, feature without an ID, bounding box round trip, six-number bounding box, wrong type, polygon and missing ID rejected) and `CookbookNavPlaceTest` (every `navPlace` in the cookbook, parity with Jackson, with a minimum count so an empty sweep cannot pass).
- Still bridged: non-image services only.

### Done: whole-cookbook round trips (all root types)

- `CookbookRoundTripTest` sweeps every cookbook root document by its `type` (Manifest, Collection, AnnotationPage and Annotation) and checks tree parity with Jackson's round trip. It asserts exact counts per type (78, 5, 8 and 2), so an empty or partial sweep cannot pass, and it fails on any unexpected root type.
- Known deviations are normalised, not asserted: the guessed thumbnail and logo `format`, and the UTC form of `navDate`. The normalisation is applied recursively and only to values that parse as dates.
- Known deviation reported, not asserted: `0229-behavior-ranges` has a trailing space in its root ID, which the public ID check rejects while Jackson accepts it.
- Tests: `CookbookRoundTripTest`.

### Next step (historical notes, now done)

- Goal: an avaje adapter for annotations that picks the class from `motivation` (painting, supplementing, other `WebAnnotation`s) and reads straight from the stream, without the tree-then-`convertValue` round trip the Jackson code uses.
- Copy behaviour from the Jackson classes in `src/main/java/info/freelibrary/iiif/presentation/v3/utils/json/`: `AnnotationDeserializer`, `CanvasAnnotationDeserializer`, `WebAnnotationDeserializer` (reading) and `PaintingAnnotationSerializer`, `SupplementingAnnotationSerializer`, `WebAnnotationSerializer` (writing). Reuse `TargetAdapter` for `target`; bridge `body` and other unported types through `JacksonBridgeAdapter`.
- Test it like the existing stage: extend `CookbookFragmentTest` (or add a sibling) to extract every annotation from the cookbook fixtures, round-trip it through avaje, assert parity with Jackson and report fidelity; add a focused `*AdapterTest` for each motivation plus an unknown/missing motivation.
- Expect to split the adapter (PMD) the way `TargetAdapter` is split.

### Done: hand-written link-property adapters (public API only)

- Decision: `Homepage`, `SeeAlso` and `Rendering` keep their model code unchanged (no mix-ins, no package-private accessors, no generator). `HomepageAdapter`, `SeeAlsoAdapter` and `RenderingAdapter` read through the public constructors and setters, and write through the existing getters. The shared six JSON fields are handled by `LinkFieldsCodec`, with the `LinkFields` record as the carrier.
- `MediaTypeAdapter` (with the extension-guessing fallback from `MediaTypeDeserializer`) and `LenientStringListAdapter` (single string or array, Jackson's `ACCEPT_SINGLE_VALUE_AS_ARRAY`) are registered in `IIIFJsonb`. `serializeEmpty(false)` matches Jackson's `NON_EMPTY`.
- A missing label on a homepage or rendering throws `IllegalArgumentException`, because the public constructors require one. Jackson accepts this input through its private constructor; the cookbook sweep finds no such case.
- Tests: `LinkPropertyAdapterTest` (homepage round trip, single-string language, rendering profile, missing label rejected, empty languages omitted) and `CookbookLinkPropertyTest` (every `homepage`/`seeAlso`/`rendering` fragment in the cookbook, parity with Jackson).
- Why the generator was dropped (findings from scratch compiles):
  - An `Optional<X>` getter over an `X` field does not compile in generated code, and this model has many such getters (`getFormat()`, `getProfile()`, `SeeAlso.getLabel()`).
  - The generator needs package-private accessors named after the JSON properties (`id()`, `profile()`, `language()`), which would add serialization-only methods to the model.

### Done: Jackson removed from the avaje code

- `JacksonBridgeAdapter` is deleted. No class in the `jsonb` package imports Jackson or the Jackson-based `JSON` utility, and `JacksonFreeTest` guards that.
- Tree-first readers (annotations, pages, canvases, manifests, ranges, collections, annotation collections, services, navigation places, content resources) use the new `JsonTree` instead of Jackson's `JsonNode`. The change was mechanical: the call sites keep the same method names, and `JsonTree` follows Jackson's semantics for them.
- The fallbacks are gone:
  - `ContentResources` rejects an unsupported content class with `IllegalArgumentException` instead of binding it through Jackson. `SpecificResource` bodies, which used to take that path (`0045-css`, `0299-region`, `0022`, `0040`, `0258`), now go through the registered `Target` adapter.
  - `PartOfAdapter` writes embedded placeholder and accompanying canvases through their adapters and rejects any other unsupported embedded resource, instead of writing it through Jackson.
- Model change, additive only: `OtherContent` gained a public `OtherContent(String)` constructor (invalid JSON gives `IllegalArgumentException`) and a public `toJSON()`, so the avaje code can carry unknown content without Jackson types. The `JsonNode` constructor and getters are unchanged.
- Finding: under `serializeNulls(false)` the avaje writer drops a field whose value is `null`, together with its name. `JsonTrees.write` turns null output on just for that value, so unknown content keeps its nulls.
- Finding: a string annotation body must be wrapped as a JSON string (`toString()`), not passed as raw text, or `new OtherContent(String)` would try to parse the URL as JSON. `TextualBodyAdapterTest.testStringBodyIsKept` covers this.
- Tests: `JsonTreeTest`, `JacksonFreeTest`, `OtherContentTest` (text round trip with non-ASCII, invalid JSON rejected), `TextualBodyAdapterTest` (string body). Full `mvnd -B verify -Dgpg.skip` passes: 1,523 tests, 0 Checkstyle violations, PMD clean. `JsonTree` carries class-level `TOO_MANY_METHODS` and `CYCLOMATIC_COMPLEXITY` suppressions, as a node type needs many small accessors.

### Done: JVM and native-image benchmarks

A step-by-step guide to running the benchmarks and reading their results is in `docs/content/en/docs/benchmarks/_index.md` (the "Micro Benchmarks" page of the docs site).

Setup (opt-in `benchmark` Maven profile; sources in `src/jmh/java`, not compiled or checked by the normal build):

- `BenchmarkCorpus` (run once on the JVM) writes `target/jmh/cookbook-manifests.txt` (the 77 cookbook manifests both libraries read; `0229` is skipped for its trailing-space ID) and `target/jmh/large-manifest.json` (1.6 MB, 1,000 canvases repeated from the cookbook with unique IDs, no `structures`/`start`).
- `BenchmarkOps` holds the timed operations; `SerializationBenchmark` is the JMH class (average time, 1 fork, 3×2 s warm-up, 5×2 s measurement, `-prof gc` for allocation).
- `AvajeNativeBenchmark` / `JacksonNativeBenchmark` (with `NativeTimer`) are plain `main` programs that read the large manifest 20 times untimed, then N times timed. The profile builds each into its own native image with the project's `native-maven-plugin` (metadata repository on, `-O3`). The plugin keeps only classpath entries that exist as files, so the profile copies the runtime jars to `target/benchmark-lib` without versions and lists each one; update that list if a runtime dependency is added.
- The avaje image leaves out the library's shipped `reachability-metadata.json` (`--exclude-config`) and uses its own trace; the Jackson image uses the library's metadata plus its own trace. Both traces must exist before the native build.

Commands:

```
mvnd -B -q -Pbenchmark test-compile -Dgpg.skip
mvnd -B -q -Pbenchmark dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/jmh-classpath.txt
CP="target/test-classes:target/classes:$(cat target/jmh-classpath.txt)"
java -cp "$CP" info.freelibrary.iiif.presentation.v3.jsonb.BenchmarkCorpus
java -cp "$CP" org.openjdk.jmh.Main SerializationBenchmark -prof gc
# native: trace each benchmark, then build both images and run them
for lib in Avaje Jackson; do java -agentlib:native-image-agent=config-output-dir=target/jmh/$(echo $lib | tr A-Z a-z)-agent \
    -cp "$CP" info.freelibrary.iiif.presentation.v3.jsonb.${lib}NativeBenchmark 1; done
mvnd -B -Pbenchmark package -DskipTests -Dgpg.skip -Dcheckstyle.skip -Dpmd.skip -Dmaven.javadoc.skip=true
target/avaje-benchmark 100; target/jackson-benchmark 100
```

JVM results (JDK 25.0.2, 16 cores; µs per operation over the whole dataset, allocation per operation):

| Operation | Cookbook (77 docs) | Large manifest |
|---|---|---|
| Jackson read | 2,501 µs, 5.8 MB | 10,766 µs, 23.5 MB |
| avaje read | 5,934 µs, 13.6 MB (2.4× slower) | 30,583 µs, 69.8 MB (2.8× slower) |
| Jackson write (compact / indented) | 1,285 / 1,346 µs, 1.7 MB | 8,014 / 7,927 µs, 17.4 MB |
| avaje write | 442 µs, 0.7 MB (2.9× faster) | 2,934 µs, 5.9 MB (2.7× faster) |
| Jackson tree only | 427 µs | 2,304 µs |
| avaje `JsonTree` only | 530 µs | 3,224 µs |
| avaje tokenize only (floor) | 151 µs | 1,238 µs |

Native-image results (GraalVM CE 25.0.2, large manifest, 100 timed reads, three runs):

| | avaje | Jackson |
|---|---|---|
| Time per read | 82–87 ms | 23–25 ms |
| Binary size | 22.1 MB | 39.5 MB |
| Peak memory (21 reads) | 131 MB | 167 MB |
| Reflection entries in the trace | 9, none for project classes | 81, 65 for project classes |
| Resource entries in the trace | 15 (library message bundles) | 15 |

Findings:

- Writing is already about 3× faster with avaje and allocates about a third as much. Reading is 2.4–2.8× slower on the JVM and about 3.5× slower in a native image.
- The native-image goal is met: avaje needs no reflection entries for any model class. Its 9 entries are JDK locale data plus 3 Jackson internals that the model still reaches (for example through `OtherContent` and the `JSON` class); they would go with the rest of Jackson. The avaje image is 44% smaller.
- The library's shipped `reachability-metadata.json` covers 60 project types, but reading the large manifest needs 65. The Jackson image built with only the shipped metadata fails on `SoundContent` ("no delegate- or property-based Creator"). This is the agent-coverage risk of reflection-based binding, shown on a real manifest.
- The slow avaje read is not the tree itself: building one `JsonTree` for the whole document is about 10% of the read time. A JFR profile of the JVM read (1,443 samples) shows `JsonTree.toString` on 24% of samples and `JsonTrees.read` on 23%. The adapters hand nested values to each other as text (`fromJson(node.toString())`, 23 call sites), so each nesting level (manifest, canvas, page, annotation, body) writes its subtree back to text and parses it again. `MediaType.fromExt`/`fromString` (the format guess in the content constructors) is another 9%.
- Native images pay more for allocation (Serial GC, no JIT escape analysis), which is why avaje's read gap widens from 2.8× to 3.5× there.

Recommendation on streaming:

1. First remove the text round trips: give each tree-first adapter a package-private `fromTree(JsonTree)` and pass trees between adapters instead of text. This is mechanical, keeps all the current dispatch logic, and targets roughly the 47% of read samples spent writing and re-reading subtrees. Re-run the benchmarks after it.
2. Then, only if reads still trail Jackson by a margin that matters, stream the large containers (`items` of manifests, canvases and pages, and canvas `annotations`) straight from the reader, so trees are only built for small leaf objects. Keep trees where the type must be known before binding (annotations by `motivation`, services by `profile`, `partOf` by shape); JSON key order isn't guaranteed, so those need lookahead anyway. The whole-document tree is only about 10% of the read, so full streaming everywhere would cost a lot of code for little more gain.
3. Separately, the format guess in the public content constructors costs about 9% of the read and also causes the `format` deviation; it is a model-API decision.

### Done: trees passed between adapters (no text round trips)

- Every `fromJson(node.toString())` call in the `jsonb` package is replaced by `JsonTrees.bind(jsonb, class, node)` (annotation pages, canvases, manifests, ranges, collections, annotation collections, `partOf`, content links, providers, targets, `seeAlso`). The registered adapters are unchanged: tree-first ones take the subtree directly, streaming ones read it through `TreeReader`. Only `new OtherContent(tree.toString())` still writes text, because that public constructor takes a string.
- All cookbook parity sweeps, `CookbookRoundTripTest` and `NestedParseTest` pass unchanged. Full `mvnd -B verify -Dgpg.skip`: 1,528 tests, 0 Checkstyle violations, PMD clean. `TreeReader` has a class-level `TOO_MANY_METHODS` suppression (the methods are those of the `JsonReader` interface); the cursor is split out to satisfy the God Class rule.

Re-measured (same machine, commands and settings as above):

| Operation | Before | After | Jackson |
|---|---|---|---|
| JVM read, cookbook (77 docs) | 5,934 µs, 13.6 MB | 3,471 µs, 8.8 MB | 2,345 µs, 5.8 MB |
| JVM read, large manifest | 30,583 µs, 69.8 MB | 16,659 µs, 39.6 MB | 10,330 µs, 23.5 MB |
| JVM write, large manifest | 2,934 µs | 2,816 µs | 7,539 µs (compact) |
| Native read, large manifest | 82–87 ms | 38.8–39.8 ms | 21.0–21.4 ms |
| Native binary size | 22.1 MB | 22.1 MB | 39.5 MB |
| Native reflection entries for project classes | 0 | 0 | 65 |

Findings:

- Reading is now 1.5× (cookbook) to 1.6× (large) slower than Jackson on the JVM, down from 2.4–2.8×, and 1.85× slower in a native image, down from 3.5×. Allocation fell by 40%. Writing stays about 2.7× faster than Jackson.
- A new JFR profile of the avaje read (1,214 samples) has `JsonTree.toString` on 2 samples (was 24%). Building the tree (`JsonTrees.read`) is 14%, so streaming the large containers could save at most about that.
- Most of the remaining gap is in the public model constructors and setters, which the adapters must call because the model has no serialization-only entry points: `ContentResourceFactory.create` is 26% of samples, of which the `MediaType` guess from the ID (`fromExt`/`fromString`) is 14% and `UriUtils.checkID` (URI parsing in `AbstractResource`) 14%; HTML stripping of labels with Jsoup (`I18nUtils.stripHTML`) is 12%. Jackson pays the same Jsoup cost but not the media-type guess, and it skips ID validation because it uses the private constructors.

Recommendation: don't stream the large `items` containers yet. The tree is at most about 14% of the read, and streaming would mean rewriting the manifest, canvas, page and range readers with their lookahead rules. The larger and cheaper win is in the model: a way to build content resources without guessing the format (which also removes the `format` deviation), and cheaper ID checks. Those are model-API decisions for the user. Re-measure after them; stream only if reads still trail Jackson by a margin that matters.

## Scope and status

- [x] Add avaje-jsonb 3.16 as an optional dependency.
- [x] Add a JSONB facade and a temporary Jackson bridge.
- [x] Implement `PartOf` and `Target` adapters, including URI links and context-free embedded `partOf` resources.
- [x] Add cookbook fragment parity/fidelity tests and representative edge-case tests (all 9 pass; run with `mvnd test -Dtest='info.freelibrary.iiif.presentation.v3.jsonb.*Test'`). Full `mvnd verify` (1,403 tests, Checkstyle, PMD) passes.
- [x] Add motivation-dispatched annotation adapters (`AnnotationAdapter`; parity with Jackson for every cookbook annotation, checked by `CookbookAnnotationTest`). Full `mvnd -B verify -Dgpg.skip` passes: 1,411 tests, 0 Checkstyle violations.
- [x] Add hand-written adapters for the link-property beans (`Homepage`, `SeeAlso`, `Rendering`) using only the public model API, with `MediaType` and lenient string-list adapters (`LinkPropertyAdapterTest`, `CookbookLinkPropertyTest`). The model classes are unchanged from `develop`.
- [x] Port the I18n family (`Label`, `Summary`, `Value`) and the label/value beans (`Metadata`, `RequiredStatement`) to hand-written adapters using only the public model API (`I18nCodec`, `I18nAdapter`, `LabelValueAdapter`; `CookbookI18nTest`, `I18nAdapterTest`). `Label` is no longer bridged through Jackson, including in the annotation adapter.
- [x] Port the selectors, `Stylesheet` and `TextGranularity` to hand-written adapters (`SelectorAdapter`, `SelectorReader`, `StylesheetAdapter`, `TextGranularityAdapter`), and write annotation and target selectors through them. Covered by `SelectorAdapterTest` and the cookbook annotation and fragment sweeps.
- [x] Port `TextualBody` and `OtherContent` natively through `ContentResources`, read the target selector from the stream, and drop the unused `useURIs` flag from `TargetAdapter` (`TextualBodyAdapterTest`). Full `mvnd -B verify -Dgpg.skip` passes: 1,433 tests, 0 Checkstyle violations, PMD clean.
- [x] Port the image, video, sound, text, dataset and model content resources to hand-written adapters (`ContentResourceAdapter`, `ContentResourceFactory`, `ContentResourceWriter`, `ContentLinks`, `ContentBridged`), with `ContentResourceAdapterTest` and `CookbookContentTest`. Full `mvnd -B verify -Dgpg.skip` passes: 1,439 tests, 0 Checkstyle violations, PMD clean.
- [x] Port `Provider` to a hand-written adapter using only the public model API (`ProviderAdapter`), used by `ContentBridged` and `ContentResourceWriter` (`ProviderAdapterTest`, `CookbookProviderTest`). Full `mvnd -B verify -Dgpg.skip` passes: 1,445 tests, 0 Checkstyle violations, BUILD SUCCESS.
- [x] Port image services (`ImageService2`/`ImageService3`, including tiles, sizes, formats, qualities and nested services) to a hand-written adapter using the public model API (`ServiceAdapter`, `ServiceWriter`; `ServiceAdapterTest`, `CookbookServiceTest`). Other service types still go through the Jackson bridge.
- [x] Port annotation pages to a hand-written adapter using only the public model API (`AnnotationPageAdapter`), used by `ContentBridged` and `ContentResourceWriter` (`AnnotationPageAdapterTest`, `CookbookAnnotationPageTest`).
- [x] Port `Canvas`, `PlaceholderCanvas` and `AccompanyingCanvas` to a hand-written adapter using only the public model API (`CanvasAdapter`; `CanvasAdapterTest`, `CookbookCanvasTest`). `AbstractCanvas` is now public, which is the only model change.
- [x] Fix the nested-parse failure with lock-free buffer recycling (`NestedParseTest`) and bind `CanvasContent` natively for annotation bodies and target sources (`ContentResourceAdapterTest`).
- [x] Port `Start` and `Manifest` to hand-written adapters using only the public model API (`StartAdapter`, `ManifestAdapter`; `ManifestAdapterTest`, `CookbookManifestTest`). Navigation place is still bridged.
- [x] Port `Range` (manifest `structures`) to a hand-written adapter using only the public model API (`RangeAdapter`; `RangeAdapterTest`, `CookbookRangeTest`). Range canvases are written without empty items, as Jackson does.
- [x] Replace the `PartOf` embedded-resource bridge with native dispatch by IIIF type, writing embedded manifests and collections without `@context`, and add `AnnotationCollectionAdapter` (`PartOfAdapterTest`, `CookbookFragmentTest`, `CookbookCollectionTest`).
- [x] Port `NavPlace` (GeoJSON feature collections, geometries, properties and bounding boxes) to hand-written adapters using only the public model API (`NavPlaceAdapter`, `GeoJsonCodec`; `NavPlaceAdapterTest`, `CookbookNavPlaceTest`). Bounding boxes are a deliberate deviation, since Jackson cannot read them.
- [x] Port the non-image services (auth cookie, auth token, physical dimensions, GeoJSON, other services and bare strings) to the public model API (`OtherServiceReader`, `OtherServiceWriter`; `OtherServiceAdapterTest`, `CookbookServiceTest`). No service type uses the Jackson bridge now.
- [x] Remove the text round trips between tree-first adapters (`TreeReader`, `JsonTrees.bind`; `TreeReaderTest`) and re-benchmark: JVM read 1.5–1.6× Jackson (was 2.4–2.8×), native 1.85× (was 3.5×).
- [ ] Decide on the model-API costs that now dominate reading (format guess and ID checks in the public constructors) before deciding whether to stream the large `items` containers; see the trees-passed Done section. The generator is not used; see the link-property decision.
- [x] Port root collections to a hand-written adapter using only the public model API (`CollectionAdapter`, `CollectionReader`, `CollectionWriter`; `CollectionAdapterTest`, `CookbookCollectionTest`). Collection items are built through a stand-in resource, a model-API friction point recorded in the Done section.
- [x] Run whole-cookbook round trips for the remaining root types (`CookbookRoundTripTest`: 78 manifests, 5 collections, 8 annotation pages and 2 annotations, with parity against Jackson).
- [x] Remove Jackson from the avaje code: `JsonTree`/`JsonTrees` replace Jackson's tree, `JacksonBridgeAdapter` is deleted, the content and `partOf` fallbacks are gone, and `JacksonFreeTest` guards the package (`JsonTreeTest`). Full `mvnd -B verify -Dgpg.skip` passes: 1,523 tests, 0 Checkstyle violations, PMD clean.
- [x] Benchmark on the JVM (JMH) and native-image builds; compare native reflection metadata and binary size (`benchmark` profile, `src/jmh/java`; results in the benchmark Done section).

## Known compatibility questions

- `Target` serialization currently emits type `Canvas` for both manifest and canvas targets.
- `Target` deserialization handles `partOf` as either one object or an array.
- Embedded `PartOf` resources must omit `@context`; reference serialization depends on the per-call `JSON.URI_LINKS` attribute (string value `IIIF_URI_REFS`). avaje has no per-call attributes, so `IIIFJsonb` holds two `Jsonb` instances instead: `standard()` and `uriLinks()`.
- A bare `partOf` URI has no type, but the current `PartOf` model requires an ID and type for object-form references; the spike preserves it as a URI string and cannot convert it to object form without a type.
- Whole-manifest tests require many model adapters, so the first tests should isolate `target` and `partOf` fragments.

## Findings and gaps

- Bare URI-form `partOf` values do not carry the resource type required by the existing model; the adapter preserves them as strings, but object-form serialization cannot be lossless without a model/API change.
- avaje `JsonReader.readRaw()` fails (`StringIndexOutOfBoundsException`/`JsonEofException`) when the value is the whole input, e.g. a top-level fragment. The adapters stream avaje tokens into a tree (`JsonTrees.read(JsonReader)`, originally `JacksonBridgeAdapter.readTree`) instead of using `readRaw()`.
- Adapters must call `currentToken()` before inspecting a top-level value; it advances the reader to the first token.
- Content resource parity: `CookbookContentTest` allows one deviation (a guessed `format` on four thumbnails and logos) and fails on anything else. The public constructor guesses media types from the ID, and it has no way to clear that guess, so this needs a model API decision; avaje matches Jackson's other output.
- Cookbook fragment parity with Jackson holds for every `target` and `partOf` fragment. Three types of spec-tolerated differences are handled by `JsonEquivalence`:
  - `0045-css` targets: `FragmentSelector` adds a default `conformsTo`.
  - `0309-annotation-collection` embedded `partOf`: URI-string `first`/`last` become `{id, type: AnnotationPage}` objects.
  - Single value vs. one-element array: `language`, `@context`, and `motivation`.
- Provider parity with Jackson holds for every `provider` in the cookbook. The one allowed deviation is a guessed logo `format` (`0234-provider`, `.png` logo), the same as the content-logo deviation above.