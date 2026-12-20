# Technical notes

[Project overview](../README.md)

## Build internals

Note: mixins are written against the vanilla MCP classes on the compile classpath;
OptiFine-only members are accessed via `@AccessibleOperation`

Compilation and `runClient` share a dedicated `optifine` dependency, remapped from the official G5
namespace to MCP with Minecraft's class hierarchy. The hand-decompiled `_unpatched_srg` artifact is a
compilation reference and cannot be used as a runtime distribution.

The packaged `mods.Hileb.optirefine.optifine.Config` type is a compile facade. Typed ASM mapping
redirects its references to OptiFine's default-package `Config`, including descriptors, signatures,
annotations, handles and dynamic constants. Ordinary OptiRefine helper classes are handled without
individual target registration; completed mixin targets use the same mapper after extension lowering.
Bootstrap/library classes are checked for forbidden facade dependencies in the runtime artifact.

Mixin-owned handlers and internal helpers use `optiRefine$` followed by an action and its purpose,
such as `optiRefine$drawExperienceTextWithCustomColor`. Constructor aliases, explicit-descriptor
access bridges and access-control markers follow the same convention; access-only fields end in
`Access`. Native members, exported OptiFine APIs and interface implementations retain their bound
names. Soft-interface prefixes such as `srrl$` remain separate so Mixin does not mistake ordinary
handlers for interface methods. Parameter names describe their role; annotation target names and
descriptors continue to identify the original runtime members.

The naming refactor is checked against the compiled baseline: 153 mixin classes, 1,286 methods
and 732 fields retain identical instructions, constants, annotation targets and bound/exported
contracts after normalizing renamed identifiers. The comparison covers 508 method-symbol and
22 field-symbol renames; its report is `build/reports/mixin-naming/bytecode.txt`.

The renamed build also passes real-client startup, debug text, normal/Fast Render, zoom release,
internal shaders on/off, video/skin settings and world exit. Controlled render failures check
matrix/lightmap/model context restoration, texture bindings, sprite ordering and display-list
cleanup. Results and captures are in `build/reports/mixin-naming/`.

## Core architecture

`OptiRefineCore` is the FML callback adapter. `OptiRefineBootstrap` owns transformer registration
and the launch source; `ModMetadataLoader` reads folder/JAR metadata independently, and
`OptiRefineModContainer` adapts that metadata and source to Forge. Default and optional-mod Mixin
policies live in `core.mixin`.

`MixinPostProcessor` tracks pending targets by `ClassNode` identity and processes each completed
target from `IExtension.export`, after MixinExtras' late injectors. Its order is extension lowering,
Config facade mapping, residual-reference verification, then final diagnostic output. The extension
engine has ordered class, method, cleanup, field-alias and call-rewrite phases. Failures retain the
original cause and report the class, phase, namespace status, member and annotation.

`optirefine.modules.json` is the authoritative ordered mixin list. It declares G5 base, platform
repairs, modern resource/CEM/shader groups and their shared client lifecycle dependency. Resource
processing generates the default configuration's static common/client/server arrays so Unimined
can remap every entry; the runtime plugin validates the selected side's dependencies. Common
entries precede side entries, and the baseline order of 17 common/server and 152 total client
mixins is preserved. These groups do not introduce feature-disable switches.

`ShaderPackState` owns one pack's compute programs, prepare/shadowcomp custom textures and shadow
alternates. G5 color/depth targets and gbuffers textures are borrowed. Closing a state releases
owned resources once and clears borrowed references; the program registry, uniform objects and
capability buffers retain game lifetime. Pack states are created at load boundaries, not per frame.

`./gradlew build` runs 34 persistent JVM contracts, including generated-class execution,
constructor helpers, alias chains, MCP/SRG selection, late-added calls, facade handles,
runtime-artifact reference boundaries and macro-expanded shader uniform metadata. JVM results
are in `build/reports/tests/test/`.

`./gradlew verifyClientContracts` launches an isolated MCP development client under
`run/client-contracts`. Forge discovers the development Jar and test mod in `mods/`. The launcher
removes project source outputs and the command-line coremod request from its inherited settings,
so Foundation first looks up the coremod after its Jar is available.
`./gradlew verifyRuntimeClientContracts` remaps the contract mod to SRG
and launches the final runtime Jar with official G5, the original Minecraft client and the
installer's production Cleanroom Jar under `run/runtime-client-contracts`, using the installer's
entry point and runtime libraries. Both suites verify the Minecraft namespace and the installed
OptiRefine Jar before creating a world. They require OpenGL 4.3 and a focusable desktop.
Build and release CI run the production SRG suite. The MCP suite is for local development.
CI reuses the runner's installed native packages and caches downloaded Ubuntu package archives
by their resolved versions. The production report retains the OpenGL and window manager logs.

Reports and captures are in `build/reports/client-contracts/` and
`build/reports/runtime-client-contracts/`; production reports also retain launch provenance and
game logs. The baseline mixin order proof remains in `build/reports/architecture/module-order.txt`.

## Runtime optimizations

Modern `prepare` and `shadowcomp` passes build ordered active-program arrays when a pack finishes
loading. Empty groups return without scanning their 100 registry slots. Compute-only programs stay
in these arrays; reload replaces them, and resize retains the same programs and execution order.

The `Shaders.useProgram` return hook binds image textures even when the requested program is
already active. Compute and modern stage callers use that binding instead of repeating it.
Image/texture memory barriers and final state restoration remain in place.

Quad sprite sorting reuses a builder-owned scratch array, grows it only when required and clears
its used entries after sorting. Saved vertex states retain independent sprite arrays. Real-client
checks cover repeated sorting, growth, builder isolation and snapshot restoration.

Face orientation uses scalar vector arithmetic and a private cached facing array. Expanded Forge
quad normals use the same scalar cross product and vecmath reciprocal normalization; compact
quads retain Forge's original call. Floating-point operation order, direction ties and degenerate
or non-finite inputs retain their existing results. Real-client geometry contracts compare both
vertex layouts against the vector implementations and check unrelated vertex attributes.

Native-client instrumentation against baseline `2ceffbd` records:

| Probe | Before | After |
| --- | ---: | ---: |
| Allocated bytes for 100,000 face-orientation calls | 4,000,056 | 56 |
| Image bindings for 300 compute dispatches | 4,800 | 2,400 |
| Program checks for 100 calls to each empty stage group | 20,000 | 0 |

The compute samples retain 900 image/texture memory barriers. The Java 25 build passes 26 JVM
contracts; the real client passes 8,208 geometry cases and all nine shader fixtures, including
resize, reload and owned/borrowed resource lifetimes. Raw samples and methodology are in
`build/reports/performance-20261115/`; client captures remain in `build/reports/client-contracts/`.
These are allocation and call-count measurements, not an FPS benchmark. The isolated test fixture
disables the splash screen so startup warnings are logged without waiting for a keypress.

Shader metadata checks reuse compiled dispatch patterns. Macro expansion allocates its output
builder only after finding a replacement, retaining quoted replacements and the 16-pass limit.
Parser checks cover unchanged lines, chained macros, fixed/relative groups and malformed input.

Modern/legacy resource name translations are cleared when Minecraft starts a resource refresh.
Names requested during loading remain cached until the next refresh. Real-client checks cover
cache eviction and unchanged ZIP/folder lookup, same-pack precedence and cross-pack priority.

AF, custom-item and alternate-block settings request texture/model reloads instead of every
resource category. This respects Forge's `client.selectiveResourceReloadEnabled` setting, which
defaults to false. The isolated client fixtures enable it and compare actual CIT models, atlas
sprites and reloaded textures while retaining the live sound engine, translations and listeners.

Field access transformers collect ordered alias replacements, then rewrite field references in
one class-wide instruction walk. Eight generated-class cases retain byte-identical output to the
previous processor, covering alias chains, descriptors, repeated targets, foreign owners and
MCP/SRG matching; a generated chained alias also passes JVM linkage and execution.

Debug HUD performance rows are updated in one independent mutable list, avoiding an intermediate
stream result. Actual client checks verify the animation suffix and that Forge-style additions
do not leak into later calls; captures verify the rendered debug overlay.

Optimization validation results and captures are in `build/reports/optimization-proof/`.

## Runtime validation

Baseline: **Minecraft 1.12.2**, **Java 25.0.5**, **Cleanroom 0.5.17-alpha** and **OptiFine HD U G5**.

Verified in this baseline: cold startup, singleplayer entry, zoom release, normal/Fast Render,
internal shaders on/off, video/skin settings and world exit. Runtime fault injection also checks
matrix depth/content, texture/lightmap restoration, nested model/emissive context, quad/sprite
ordering and shader buffer growth/view reuse. Captures and assertions are in `build/reports/audit-runtime/`.

The Forge cutover is audited in both MCP and SRG namespaces across 481 OptiFine runtime classes;
508 transformed method bodies pass ASM stack verification, with no remaining references to the
removed Forge reflection metadata. The caller conversion removes 11 reflection argument arrays
and four primitive boxing operations.

The client checks exercise state-aware block/light/model overrides, custom item/map overrides,
entity registry aliases, chunk-cache side checks, spawn event result precedence and cancellation,
crash details, resource lookup, mod IDs and Forge custom item model loading. G5 custom item test
packs use `mcpatcher/cit/`.

Forge verification reports and captures are under `build/reports/forge-direct-*/`.

Modern backport validation passes on **OpenGL 4.6.0 / NVIDIA 582.78** with the baseline above,
in both the MCP development client and final SRG runtime Jar. Ten shader fixtures check actual
framebuffer pixels for ordered compute suffixes, compute-only composite/deferred, includes/options,
render-quality resizing, fixed/relative/zero workgroups, program conditions, prepare/shadowcomp
graphics ping-pong and graphics image reads from image unit 5. Real gbuffers/shadow GLSL samplers
also verify flipped textures and custom overrides. Native program deletion, shadow-alternate
cleanup, image unbinding and pack-off/recovery are asserted. Separate fixtures deliberately fail
compilation and active-pack resizing; the latter retains a complete game framebuffer and a
rendered vanilla world before a subsequent valid pack reload.

The same MCP and SRG suites also pass with **Mesa 25.2.8 / llvmpipe / OpenGL 4.5 compatibility**
in an isolated Windows runtime. This verifies the original pixel checks after normalizing legacy
RGBA image storage, including main/shadow stages, resize recovery and subsequent pack reloads.
The temporary per-stage diagnostics are removed from the final implementation.

ZIP/folder resource fixtures check both roots, same-pack precedence, cross-pack priority and
deduplication, then validate four real CIT model selections. A rendered pig JEM checks persistent,
independent float/boolean variables and nested context restoration. Results and captures are in
`build/reports/modern-backport/`.

The OptiFineDoc fixtures sample the final shader output and check deletion of pack-owned color
textures. They verify shadow caster switches, particle order, resource and entity selectors,
CEM geometry and hand transforms, LabPBR mip pixels, alpha cutout and the native F3+K shortcut.
The current MCP and SRG suites write results and captures to `build/reports/client-contracts/`
and `build/reports/runtime-client-contracts/`.

The native suites also render a clipped sprite view and a custom-loader sprite with AF 4×.
Pixel readback checks atlas UVs, translucent draw order and a live atlas update. The StellarCore
1.6.0 compatibility check warms its classpath asset index, then verifies that G5's patched CTM
tiles can be cached, decoded and stitched before and after resource reload.

## Modern OptiFine backports

The G5 runtime now accepts compute shader programs (`.csh` and `_a.csh` through `_z.csh`),
including compute-only deferred/composite passes. Compute shaders require **OpenGL 4.3**;
image load/store in graphics shaders requires **OpenGL 4.2**. Minecraft's compatibility-profile
renderer remains in use. Unsupported capabilities, image formats and invalid modern programs
produce a shader-pack error and use G5's existing pack-off path.

`prepare` and `shadowcomp` stages, through suffix `99`, share the existing program registry,
dimension overrides, conditions, options, includes and uniform updates. Image units map
`colorimg0..5` to current main textures and `shadowcolorimg0..1` to current shadow textures.
Compute dispatch supports fixed `workGroups` and render-relative `workGroupsRender`, follows
graphics ping-pong changes and applies image, texture-fetch and framebuffer barriers before later consumers. Owned
programs, custom stage textures and shadow alternates are released on uninit/reload; client
shutdown uninitializes shaders before destroying the GL context.

Packs with image uniforms allocate G5's legacy `GL_RGBA` color targets as sized `GL_RGBA8`
storage, on both main ping-pong textures and shadow targets. Image operations require sized
texture storage as well as a compatible sized image binding format.

Modern stage flips and resize operations refresh G5's gbuffers and shadow sampler bindings,
including auxiliary color buffers. Uniform metadata is read after preprocessor expansion, so
macro-defined types, names and aliases follow the compiled shader source. If an active pack's
resize fails, shader uninitialization clears borrowed main-texture aliases before G5's OFF path.

CEM adds `lerp`, boolean `ifb`, seeded `random`, `day_time` and `day_count`, plus real frame,
dimension, player position/rotation, entity rotation/ID and death-time parameters. `var.*` float
and `varb.*` boolean variables belong to each entity and are resolved through nested render
scopes. Block entity models reject entity-variable namespaces. Existing G5 expressions remain
available; functions and variables retain their float/boolean type checks. Compiled entity
variables now hold stable integer keys, and each active render scope reuses its entity's
primitive store instead of hashing and comparing the variable name on every evaluation.

Worldless block entities rendered as items obtain their CEM world from the enclosing render
scope, then the client world. A block entity's own world takes precedence. Normal returns,
nested renders and exceptions restore the previous entity, block-entity and world context.

Modern `optifine/` resource paths are accepted alongside `mcpatcher/`. Resolution preserves
resource-pack priority, prefers the modern path within a pack containing both, and deduplicates
logical rules. ZIP and folder packs, discovery and relative CIT/CTM references share this rule.
OptiFine-patched resource bytes are cached by normalized path until `Minecraft.refreshResources`
starts. This avoids repeated synchronized ZIP reads and patch application during resource
existence probes and stream opens while preserving reload visibility.

### OptiFineDoc compatibility

The format reference is upstream `OptiFineDoc` at `83d482c`. The runtime baseline remains
Minecraft 1.12.2, G5 and Cleanroom 0.5.17-alpha. [Upstream reference](https://github.com/sp614x/optifine/tree/83d482c3882bb3fcacc3c3d2ce6dcb18b39383f2/OptiFineDoc/doc)

| Format | Behavior on the G5 baseline |
| --- | --- |
| `shaders.txt` | `RENDERTARGETS` maps each fragment output location to the corresponding entry in the target list. Legacy `DRAWBUFFERS` also accepts targets 8 and 9. Color samplers extend to `colortex15`, using units 16–23 for `colortex8..15`. A pass can write at most eight outputs, subject to the driver's limits. |
| `shaders.properties` | `size.buffer.*` accepts pixel sizes and render-relative sizes for prepare, deferred and composite passes. A pass's sized outputs share a size. `shadowTerrain`, `shadowEntities`, `shadowBlockEntities`, `shadow.culling` and `particles.before.deferred` control the existing renderer. Omitted switches retain the G5 defaults. |
| `cem_animation.txt` | Typed `print` and `printb`, live entity predicates, and separate Boolean `visible` and `visible_boxes` variables. `visible_boxes=false` hides a part's geometry while its children still render. |
| `cem_model.txt`, `cem_part.txt` | `sizesAdd` overrides `sizeAdd` for boxes and applies separate inflation on each axis. JEM and JPM held-item attachment points use the left and right paths of the 1.12.2 held-item layer. |
| `cit_single.properties`, `random_entities.properties` | CIT accepts registry names and numeric IDs in `enchantments`, which takes precedence over `enchantmentIDs` when both are present. NBT rules support `range:`, `exists:` and composable `raw:`. Random entity rules accept `colors`, `sizes`, `nbt` and `blocks`. Digit-ending texture names accept both variant suffix spellings, with resource-pack priority first and the dotted spelling preferred within a pack. |
| `ctm.properties` | `connect=state` compares listed block-state properties and works with Forge extended states. Existing G5 CTM rules retain their 1.12.2 metadata semantics. |
| `texture.properties` | `alpha.cutout` clears pixels below the configured threshold in block-atlas sprites processed by G5's transparent-color correction. `format=lab-pbr/1.3` generates shader format macros and preserves the material ranges in specular mipmaps. Resource reload reapplies the active pack's settings. |
| `debug_keys.txt` | F3+K loads visible chunks. The G5 F3+L shortcut also remains available. F3+O opens shader options and F3+R reloads the shader pack. |

Color-target mapping keeps the native G5 textures borrowed and allocates the additional or
sized targets for the active pack. Shader reload, framebuffer resize and shutdown release the
textures and their scratch framebuffer. Extended targets require OpenGL 3.0 and enough fragment
sampler units. Image aliases still cover `colorimg0..5` and `shadowcolorimg0..1`.

Pack authors use 1.12.2 registry names, block metadata and NBT. The 1.13 flattening migration,
item data components, per-painting textures, armor trims and models for newer entities require
newer Minecraft APIs or a separate format backport. Random CEM models, render-variable animation,
indexed buffer blending, the `renderStage` uniform and the optional chunk-debug modes remain open.
G5 continues to provide the existing custom colors, palettes, lightmaps, fonts, GUIs, animations,
emissive maps, loading screens and other legacy resource formats.

## Compatibility repairs

- [#2](https://github.com/Ecdcaeb/OptiRefine/issues/2): reject back-facing polygons in the living-entity
  glow pass. Fast Render retains its depth-disabled through-wall silhouette behavior.
- [#5](https://github.com/Ecdcaeb/OptiRefine/issues/5): reset the real, remapped mouse-filter fields when
  leaving zoom, avoiding references to removed access placeholders.
- [#6](https://github.com/Ecdcaeb/OptiRefine/issues/6): preserve writable, native-order shader float
  views from byte zero, reusing them until the underlying buffer actually grows.
- [#7](https://github.com/Ecdcaeb/OptiRefine/issues/7): keep the original spawning method and its
  injection points while reusing candidate coordinates and uninitialized samples through narrow hooks.
- Separate mixins at priority 1100 keep the default resource probe and quad-sorting hooks
  compatible with VintageFix and Nothirium. The probe closes the stream opened by VintageFix.
  OptiRefine uses the active sort's permutation to keep G5 multi-texture sprites aligned with
  their quads. Nothirium's cloud update redirect also runs through the original light-update loop.
  RenderLib 1.4.5 uses vanilla anchors for its pre-Mixin transform. When both RenderLib draw calls
  are installed, OptiRefine runs their Forge render-pass hooks and supplies G5's shader state for
  entities, block entities, batches and damage overlays.
  On Cleanroom 0.7.14-alpha with official G5, Nothirium 0.4.9-beta, RenderLib 1.4.5 and
  VintageFix 0.7.2, the production client renders a pig and chest with shaders off, in the main
  and shadow passes with shaders on, and after switching shaders off. The test leaves
  `mixin.resourcepacks=true`, verifies dynamic-light registration, and checks quad/sprite alignment
  through three camera positions at AF 4. Draw counts and captures are in
  `build/issue-8/render-audit/reported-mods-after/`.
  [#8](https://github.com/Ecdcaeb/OptiRefine/issues/8)
- Block-part rotation uses the runtime parser, allowing Universal Tweaks to widen the angle
  range. The five-argument `BufferBuilder.putColorRGBA` uses Forge's implementation.
- The world render pass reads Kirino's settings through the configuration API available on
  the running Cleanroom version. Both configurations retain the same headless rendering phases.
- The client frame loop disables fixed-function lighting after the framebuffer presentation call
  returns. This clears the item lighting left by tooltips even when Fast Render skips the
  framebuffer copy and the hidden HUD skips toast rendering. The MCP and SRG client suites
  draw the real creative inventory and compare sky pixels before, during and after the Stone
  tooltip. All three samples measured 53.828 on the GTX 1050 with NVIDIA 582.78.
  [OptiFine #7769](https://github.com/sp614x/optifine/issues/7769)

Rendering additions restore their owned matrix, texture, lightmap, shader and emissive scopes after
exceptions and nested calls. Custom-model context is restored to its enclosing renderer; zero model
scales no longer require reciprocal scaling, and failed sprite compilation closes its display list.
Other repairs cover shader vertex formats/caches, texture/resource lifetimes, chunk/VBO ownership,
settings persistence and constructor initialization order.

G5 release and 64-bit Java chat notices consume their one-shot flags; release notices retain
the download link. Vanilla chat replacement preserves typed text and third-party subclasses.
`/reloadChunks` and `/reloadShaders` complete locally, enter sent history and execute locally;
ordinary commands still use the normal chat pipeline. The F3+L visible-chunk loader preserves
the advancements-key exception, consumes F3 release and restores chunk-loading settings.

Forge rendering/spawning hooks and custom vertex formats remain in the execution path. Exception
cleanup and resource-lifetime repairs intentionally correct inherited G5 defects as well as porting
errors. These changes retain Runtime Alpha status; arbitrary mod combinations, resource packs and
external shader packs need their own verification.

OptiFine G5's Forge integration uses direct method calls and field access for custom item models,
connected textures, chunk caches, shader passes and Forge helpers. The Forge reflection metadata
table is removed; these calls no longer allocate reflection argument arrays or box primitive
arguments. The remaining vanilla-model and optional-mod reflectors retain deferred resolution.
This conversion targets G5's bytecode and the Cleanroom API above; changed layouts fail explicitly.


