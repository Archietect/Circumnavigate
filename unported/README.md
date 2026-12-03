# Upstream 1.21.1 sources kept for reference

These files are **not compiled**. They document how Circumnavigate's original 1.21.1 build achieved each
behaviour, and record why the 26.3 port uses a different hook.

## `mixin-debug`

| File | Status |
| --- | --- |
| `SharedConstantsMixin` | Ported as `mixin/debug/SharedConstantsMixin` (sets `IS_RUNNING_IN_IDE` in dev mode, which grants debug-subscription permissions). |
| `DebugPacketsMixin` | Obsolete. 26.3 replaced debug packets with `DebugSubscriptions` (`ENTITY_PATHS`, `NEIGHBOR_UPDATES`, `STRUCTURES`, ...). The port requests these in `mixin/client/debug/ClientDebugSubscriberMixin` and, in dev mode, allows every player's subscriptions via `mixin/debug/ServerDebugSubscribersMixin` (upstream broadcast to all players). |
| `PathMixin` | Obsolete. `PathFinder#setCaptureDebug` + `Path#setDebug` now populate `Path.DebugData` when a client subscribes to `ENTITY_PATHS`. |
| `ServerLevelMixin` | Obsolete. Structure debug values are registered through `DebugValueSource`/`DebugSubscriptions.STRUCTURES`. |

## `mixin-worldgen`

| File | Status |
| --- | --- |
| `SimplexNoiseMixin` | Ported as `mixin/worldgen/SimplexNoiseMixin`. |
| `BlendedNoiseMixin` | Replaced by `NoiseFunctionSamplerMixin`: 26.3 compiles blended noise into `NoiseFunction.Sampler`s over `NoiseStack`s. |
| `NormalNoiseMixin`, `PerlinNoiseMixin` | Replaced by `NoiseStackMixin` / `NoiseStackSpecializedMixin`. `NormalNoise` is now only a parameter holder; `PerlinNoise` is always a `NoiseStack` layer. |
| `ImprovedNoiseMixin`, `PerlinSimplexNoiseMixin` | Obsolete: `ImprovedNoise` and `PerlinSimplexNoise` no longer exist in 26.3. |
| `other/SurfaceSystemMixin` | Ported as `worldgen/MaterialSystemMixin` (`SurfaceSystem` became `MaterialSystem`). |
| `other/NoiseBasedStateProviderMixin`, `other/DualNoiseProviderMixin` | Ported unchanged. |
| `other/densityFunctions/DensityFunctions$NoiseMixin` | Replaced by `NoiseFunctionSamplerMixin`. |
| `other/densityFunctions/DensityFunctions$ShiftedNoiseMixin` | Replaced by `NoiseFunctionShiftedXyzSamplerMixin` and `NoiseFunctionShiftedXzSamplerMixin`. |
| `other/densityFunctions/DensityFunctions$ShiftNoiseMixin` | Replaced by `ShiftNoiseShiftBSamplerMixin` (`ShiftNoiseFunction.ShiftB`). |
| `other/densityFunctions/DensityFunctions$WeirdScaledSamplerMixin` | Obsolete: the class no longer exists; its noise lookups compile through the sampler hooks above. |
| `other/densityFunctions/DensityFunction$NoiseHolderMixin` | Obsolete: the 1.21 implementation was fully commented out and `NoiseHolder` no longer samples noise in 26.3. |

## `client-debug`

| File | Status |
| --- | --- |
| `ChunkBorderRendererMixin` | Ported as `mixin/client/debug/ChunkBorderRendererMixin` (cancels `emitGizmos` and re-emits the wrapped border lines). |
| `DebugScreenOverlayMixin` | Replaced by `client/gui/debug/WrappingDebugEntry` + `mixin/client/debug/DebugScreenEntriesMixin` (26.3 debug HUD is entry-based). |
| `DebugRendererMixin` | Ported as `mixin/client/debug/DebugRendererMixin`, appending renderers to 26.3's `DebugRenderer` list. |
| `KeyboardHandlerMixin` | Ported as `mixin/client/debug/KeyboardHandlerMixin` against 26.3's `KeyEvent` API. |
