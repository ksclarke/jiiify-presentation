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
- PMD enforces complexity limits and the "God Class" rule. That's why `TargetAdapter` delegates reading to its inner `TargetFields` class and source-type selection to `TargetSources`, and why `PartOfAdapter` has separate `readReference`/`readEmbedded` methods. Split new adapters the same way rather than adding `@SuppressWarnings`. The spike adds no PMD suppressions, and the model classes match `develop`.
- PMD also flags a field and a method with the same name (hence `STANDARD_JSONB`/`URI_LINKS_JSONB` in `IIIFJsonb`).

### File map

Main code, `src/main/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `IIIFJsonb` — builds and holds the two `Jsonb` instances (`standard()`, `uriLinks()`) and registers the spike adapters; the entry point for spike code and tests.
- `JacksonBridgeAdapter` — temporary bridge for types not yet ported. Reads by streaming avaje tokens into a Jackson tree (`readTree(JsonReader)`) and binding it (`treeToValue`); writes through cached Jackson `ObjectWriter`s via `writeRaw(...)`, optionally without `@context` (`ContextFilterProvider`) and with `JSON.URI_LINKS`. Avoids `JSON.copy()`.
- `PartOfAdapter` — `partOf` as URI string, `{id, type}` reference, or embedded resource (bridged by `type`, written without `@context`). Mirrors `utils/json/PartOfSerializer` and `PartOfDeserializer`.
- `TargetAdapter` (with inner `TargetFields`) — annotation `target` as URI string or object (`SpecificResource` with `source`/`selector`/`styleClass`, `Canvas` with `partOf` as one object or an array). Mirrors `utils/json/AnnotationTargetSerializer` and `AnnotationTargetDeserializer`.
- `TargetSources` — picks the content class for a `SpecificResource` `source` by its `type`.
- `SelectorAdapter` — dispatches selectors by `type` and writes them in Jackson's field order. `SelectorReader` holds the per-type readers (`FragmentSelector` conformance check, `ImageApiSelector`, `PointSelector`, `SvgSelector`) split out to keep the adapter under PMD's God Class limit.
- `StylesheetAdapter` — painting stylesheet as a URI string or `{type: CssStylesheet, value}`.
- `TextGranularityAdapter` — text granularity as its label string.
- `ContentResources` — reads and writes content resources. `TextualBody` is handled natively (`id`, `type`, `value`, `language`, `format`, `purpose`, with empty `id` and `value` omitted); `OtherContent` is written from its stored JSON; the six content classes go to `ContentResourceFactory`/`ContentResourceWriter`; `Canvas` still goes through the bridge.
- `ContentResourceAdapter<T>` — avaje adapter registered for each of `ImageContent`, `VideoContent`, `SoundContent`, `TextContent`, `DatasetContent` and `ModelContent`; delegates to `ContentResources`.
- `ContentResourceFactory` — builds the six content classes through their public constructors and setters, dispatched by class and `type` (`classOf`). Unknown behaviours are rejected.
- `ContentResourceWriter` — writes the six content classes in Jackson's field order, with `TextContent` written as a bare string when it has only an ID (as `TextContentSerializer` does).
- `CanvasAdapter<T>` — `Canvas`, `PlaceholderCanvas` and `AccompanyingCanvas` through their public constructors and setters. Reads and writes the annotation pages through `AnnotationPageAdapter`; the placeholder and accompanying canvases are handled only for `Canvas`.
- `ContentLinks` — reads homepage, seeAlso, rendering, partOf, metadata and thumbnail values for content resources.
- `ContentBridged` — reads services and annotation pages through Jackson, the remaining bridged content fields. Providers go through `ProviderAdapter`.
- `ProviderAdapter` — provider (`id`, `type` must be `Agent`, `label`, `homepage`, `logo`, `seeAlso`) through the public `Provider` constructor and setters. Homepage, logo and seeAlso accept a single object or an array. Writes in Jackson's order and omits empty lists.
- `ServiceAdapter` — services. Image services (`ImageService2`/`ImageService3`, by profile) are built natively from a tree through the public model API, with nested services built the same way. Other services go through the Jackson bridge. Exposes a static `fromTree` used by `ContentBridged`.
- `ServiceWriter` — writes services in Jackson's order: image services natively (tiles, sizes, formats, qualities, protocol, nested services), other services through the bridge.
- `AnnotationPageAdapter` — annotation pages (`id`, `type`, `@context`, shared fields, `items`, `next`, `prev`). Reads the page as a tree, builds each item through the registered `Annotation` adapter, and writes `next`/`prev` as nested pages or as ID strings with URI links. Used by `ContentBridged` and `ContentResourceWriter`.

Tests, `src/test/java/info/freelibrary/iiif/presentation/v3/jsonb/`:

- `CookbookFragmentTest` — walks every `src/test/resources/cookbook/**.json`, extracts every `target` and `partOf` value, round-trips it through avaje, asserts parity with Jackson's round trip, and reports fidelity differences against the original (by file and JSON path).
- `PartOfAdapterTest`, `TargetAdapterTest` — focused edge cases (reference/URI-link/embedded/missing-type `partOf`; string, `SpecificResource` and `Canvas`-with-`partOf` targets).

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
  - The public constructor guesses a media type from the identifier's extension (for example `.png` becomes `image/png`) and offers no way to clear it. Jackson does not add a format in these cases, so output gains a `format` for four cookbook thumbnails and logos. `CookbookContentTest` allows that one difference and rejects any other.
  - Jackson drops a language array on an `Image` body entirely, while avaje keeps it. avaje's output is the correct one and is the behaviour the adapter keeps.
  - `TextContent` with only an ID and type `Text` equals `new TextContent(id)`, so Jackson writes it as a bare string. `ContentResourceAdapterTest` expects the same.
- Tests: `ContentResourceAdapterTest` (image with service, video dimensions and duration, single and multiple languages, bare text, unknown body type kept) and `CookbookContentTest` (every content body, source, thumbnail and logo in the cookbook, parity with Jackson, one allowed deviation).

### Done: provider adapter (public API only)

- `ProviderAdapter` reads `id`, `label`, `homepage`, `logo` and `seeAlso` (single object or array) from the stream and builds the provider with the public `Provider(id, label)` constructor, then `setHomepages`, `setLogos` and `setSeeAlsoRefs`. Unknown fields are skipped.
- A provider `type` other than `Agent` is rejected, and a missing label throws `IllegalArgumentException`, because the public constructor requires one.
- `ContentBridged` reads providers through the registered adapter, and `ContentResourceWriter` writes them through the same adapter, so providers no longer use the Jackson bridge.
- Finding: a logo whose identifier ends in `.png` gains a guessed `format` (`image/png`), the same constructor behaviour as content logos. `CookbookProviderTest` allows only that field and fails on anything else. `0234-provider` is the one cookbook fixture that shows it.
- Tests: `ProviderAdapterTest` (full provider round trip, single logo object, empty lists omitted, wrong type rejected, missing label rejected) and `CookbookProviderTest` (every `provider` in the cookbook, parity with Jackson, one allowed deviation).

### Done: image service adapter (public API only)

- `ServiceAdapter` reads a service as a tree, then builds an `ImageService3` or `ImageService2` from its first profile, with the public constructors and setters. `ServiceWriter` writes it in Jackson's order: id (or `@id` for version 2), type, profile, extra formats and qualities, protocol, tiles, height, width, sizes, then nested services. Unknown formats and qualities are skipped, as Jackson does. Zero dimensions are omitted.
- Nested services are built from their trees through `ServiceAdapter.fromTree`, not through a nested avaje reader. The first version nested avaje parses inside `ProviderAdapter` and failed the provider round trip; reading services from trees removed that.
- Other services (auth, login, and so on) still go through the Jackson bridge in both directions.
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
- Decision: `CanvasContent` stays on the bridge. Making it native exposed the nested-parse failure again (see the finding below), so it was reverted for this stage.
- Finding: a canvas nested inside a native content source failed when its shared fields were read while the outer reader was active. The source path keeps the bridge until the nested-parse issue is resolved.
- Tests: `CanvasAdapterTest` (full canvas parity with painting, supplementing and commenting pages; page split; placeholder and navigation date; wrong behaviour and missing ID rejected; no `@context`) and `CookbookCanvasTest` (every `type: Canvas` in the cookbook, parity with Jackson, with the thumbnail format deviation allowed). Full `mvnd -B verify -Dgpg.skip` passes: 1,468 tests, 0 Checkstyle violations, BUILD SUCCESS.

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
- [ ] Port the remaining bridged parts: content sources and bodies for canvases (`CanvasContent`), the non-image services, the `PartOf` embedded resource bridge, and the remaining model beans (the generator is not used; see the link-property decision).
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
- Content resource parity: `CookbookContentTest` allows one deviation (a guessed `format` on four thumbnails and logos) and fails on anything else. The public constructor guesses media types from the ID, and it has no way to clear that guess, so this needs a model API decision; avaje matches Jackson's other output.
- Cookbook fragment parity with Jackson holds for every `target` and `partOf` fragment. Four fragments differ from the original cookbook JSON, the same way Jackson's round trip does:
  - `0045-css` targets: `FragmentSelector` adds a default `conformsTo`.
  - `0309-annotation-collection` embedded `partOf`: URI-string `first`/`last` become `{id, type: AnnotationPage}` objects.
  These are existing model behaviours, not adapter gaps; decide later whether to preserve the original form.
- Provider parity with Jackson holds for every `provider` in the cookbook. The one allowed deviation is a guessed logo `format` (`0234-provider`, `.png` logo), the same as the content-logo deviation above.