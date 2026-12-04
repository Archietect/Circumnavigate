# Unreleased

- Added multiplayer commands: `/circumnavigate` (alias `/circ`) with `info`, `list`, `set`, `bounds`, `shift`, `wrappedworldgen`, `preset`, `disable` and `save`. They require gamemaster permission and apply changes to a running server without a restart.
- Runtime changes now update the level transformer, the chunk distance manager and its child trackers, every player's tracking view, and all connected clients. Wrapped entities and players are moved back inside the new bounds, and the client's view/simulation distance is re-limited to the new world size.
- Wrapping settings are pushed to clients during configuration and again during play, so changes made while connected take effect immediately. Settings are persisted to `level.dat` after every change.
- Fixed the holes and missing chunks that appeared at the wrapping seams. Chunks outside the wrapping bounds are no longer treated as tracked, so they are not loaded and sent to the client where they used to overwrite the wrapped copies of in-bounds chunks.
- Re-send the player's chunk view at the new client coordinates after a large teleport, so chunks that crossed the wrap are not dropped by the client's chunk storage.
- Chunk generation is now cancelled for chunks outside the wrapping bounds, including the 26.3 terrain step.
- Fixed negative chunk coordinates being truncated instead of floored when computing the player's client chunk.

# 0.7+26.3

- Completed the Minecraft 26.3 Fabric port of upstream Circumnavigate 0.7 (Minecraft 1.21.1) with full feature parity.
- Wrapped world generation for the overworld, nether and end, including density, surface, structure and feature noise.
- Wrapped chunk sending/tracking, block, entity, redstone, light, fluid and piston updates, movement and collisions.
- Wrapping settings GUI, `level.dat` persistence and client/server synchronisation.
- Restored the F3/F6 debug tooling, dev-mode debug subscriptions and wrap-bound chunk-border gizmos.
- Added Iris `dimensionBounds` compatibility (compile-only and applied only when Iris is loaded).
- Verified with production and dev-mode client quick-play, dedicated-server generation, and seam checks on all dimensions.
