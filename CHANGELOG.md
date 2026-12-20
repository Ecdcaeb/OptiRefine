# Changelog

## 0.3.1-alpha

The tested baseline is Minecraft 1.12.2, Java 25, Cleanroom 0.5.17-alpha, and OptiFine HD U G5. [Changes since 0.3.0-alpha](https://github.com/Ecdcaeb/OptiRefine/compare/v0.3.0-alpha...v0.3.1-alpha)

- Fix a crash when standing or wall signs come back into view beyond text range or render in a shadow pass. [#10](https://github.com/Ecdcaeb/OptiRefine/issues/10)
- Cache CEM entity variables with integer keys and cache reconstructed OptiFine resources until the next resource refresh.
- Automate tag-based GitHub draft and CurseForge runtime-Jar publishing.

## 0.3.0-alpha

The tested baseline is Minecraft 1.12.2, Java 25, Cleanroom 0.5.17-alpha, and OptiFine HD U G5. [Changes since 0.2.0-alpha](https://github.com/Ecdcaeb/OptiRefine/compare/v0.2.0-alpha...v0.3.0-alpha)

- Fix G5 chunk meshes using a stale block-light value when callers query the same position with different minimum light levels.
- Apply shader entity tags to copied vertices and leave shared baked arrays and bulk vertex inputs untouched.
- Restore entity rendering state and discard unfinished Forge batches when an entity renderer fails.
- Discover compute shaders from ZIP entries and share the result between option scanning and program setup.
- Resolve the effective render layer once per block-layer iteration during chunk compilation.
- Reuse the stitched sprite list for multi-texture atlas uploads.
- Rebind shader images only when their texture or format changes within a frame and avoid a duplicate stage barrier.
- Size G5 render caches to the padded block bounds and preserve backing-cache lookups outside them.
- Publish immutable dynamic-light samples so chunk workers can evaluate lighting without the G5 update lock.
- Move compact CTM neighbor reads outside the shared quad-cache lock.
- Stop F3+L terrain scans as soon as a pass finds an empty update queue.
- Restore the TNT flash in shader packs through the `entityColor` overlay. ([OptiFine #7360](https://github.com/sp614x/optifine/issues/7360))
- Load custom skies for signed and sparse Forge dimension IDs. ([OptiFine #5527](https://github.com/sp614x/optifine/issues/5527))
- Discover CIT and CTM rules packaged in Forge mods, with user and server pack precedence. ([OptiFine #5635](https://github.com/sp614x/optifine/issues/5635))
- Preserve random parrot textures while the parrot is on a player's shoulder. ([OptiFine #7686](https://github.com/sp614x/optifine/issues/7686))
- Keep atlas mip levels with rectangular non-power-of-two sprites, including animated frames and shader sidecars. ([OptiFine #7513](https://github.com/sp614x/optifine/issues/7513))
- Backport shader expressions `biome_category`, `biome_precipitation` and their named constants. ([OptiFine #3122](https://github.com/sp614x/optifine/issues/3122))
- Render fishing lines with shader packs that use a separate entity program. ([OptiFine #5550](https://github.com/sp614x/optifine/issues/5550))
- Keep visible fishing lines when the hook's chunk section is culled. ([OptiFine #6392](https://github.com/sp614x/optifine/issues/6392))
- Keep the original chunk-render exception when a worker builds a crash report without an OpenGL context. ([OptiFine #7664](https://github.com/sp614x/optifine/issues/7664))
- Keep the sky at the same brightness while item tooltips are visible with Fast Render enabled and the HUD hidden. ([OptiFine #7769](https://github.com/sp614x/optifine/issues/7769))
- Preserve clipped glyphs and live atlas sprites when anisotropic filtering enables multi-texture drawing. [OptiFine #2267](https://github.com/sp614x/optifine/issues/2267)
- Keep built-in connected textures available with StellarCore's resource-existence cache enabled. [GreedyCraft-Cleanroom #4](https://github.com/create-xiaoyu/GreedyCraft-Cleanroom/issues/4)
- Support `RENDERTARGETS`, `colortex8..15`, and fixed and render-relative shader color targets.
- Apply documented shadow caster switches and particle ordering from `shaders.properties`.
- Backport CEM diagnostics, entity predicates, part visibility, per-axis box inflation and held-item anchors.
- Align CIT and Random Entities selectors, digit-dot random texture variants and CTM `connect=state` with OptiFineDoc.
- Load `texture.properties` alpha cutout and LabPBR normal/specular filtering with shader format macros.
- Add F3+K for loading visible chunks alongside the G5 shortcut.

## 0.2.0-alpha

The tested baseline is Minecraft 1.12.2, Java 25, Cleanroom 0.5.17-alpha, and OptiFine HD U G5. [Changes since 0.1.0-alpha](https://github.com/Ecdcaeb/OptiRefine/compare/v0.1.0-alpha...e74a9bce88339d35ee9d4b52854eee55f5885031)

### Modern OptiFine features

- Backported compute shaders, including compute-only composite and deferred passes, fixed and render-relative workgroups, and the `prepare` and `shadowcomp` stages. Compute requires OpenGL 4.3. Graphics shader image load/store requires OpenGL 4.2.
- Added CEM functions such as `lerp`, `ifb`, seeded `random`, `day_time`, and `day_count`, along with live render parameters and per-entity `var.*` and `varb.*` storage. Block entities rendered as items can evaluate CEM expressions using the enclosing render world or client world.
- Added modern `optifine/` resource paths alongside `mcpatcher/` for ZIP and folder packs. Lookup preserves pack priority and prefers the modern path within the same pack.

### Compatibility and fixes

- Fixed startup with Nothirium and VintageFix. With RenderLib installed, entities and block entities render in the normal and shader shadow passes. Multi-texture sprites follow Nothirium's quad sort, including with anisotropic filtering. Verified the combination of Nothirium 0.4.9-beta, RenderLib 1.4.5, and VintageFix 0.7.2 on Cleanroom 0.7.14-alpha with G5. [#8](https://github.com/Ecdcaeb/OptiRefine/issues/8)
- Preserved Universal Tweaks' block rotation parsing and Forge's vertex color handling. Resolved Kirino headless rendering settings through the configuration API available in the installed Cleanroom version.
- Fixed image texture storage and sampler updates for modern shader packs. Failed compilation or resizing returns to shaders off and releases pack-owned resources while preserving the game framebuffer.
- Restored local `/reloadChunks` and `/reloadShaders` completion and history, one-shot G5 chat notices, and F3+L visible chunk loading.

### Performance and validation

- Skip inactive shader stages and reuse image bindings, quad sprite sorting storage, and cached geometry data. Anisotropic filtering, custom items, and alternate blocks can reload just textures and models when Forge selective resource reload is enabled.
- Replaced G5's Forge reflection calls with direct integration and consolidated the default mixin inventory. Builds now verify runtime bytecode boundaries, and release jobs exercise both the packaged MCP development client and the final SRG runtime with reproducible shader fixtures. [Technical notes](docs/technical-notes.md)
