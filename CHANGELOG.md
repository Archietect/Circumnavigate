# 0.7+26.3

- Completed the Minecraft 26.3 Fabric port of upstream Circumnavigate 0.7 (Minecraft 1.21.1) with full feature parity.
- Wrapped world generation for the overworld, nether and end, including density, surface, structure and feature noise.
- Wrapped chunk sending/tracking, block, entity, redstone, light, fluid and piston updates, movement and collisions.
- Wrapping settings GUI, `level.dat` persistence and client/server synchronisation.
- Restored the F3/F6 debug tooling, dev-mode debug subscriptions and wrap-bound chunk-border gizmos.
- Added Iris `dimensionBounds` compatibility (compile-only and applied only when Iris is loaded).
- Verified with production and dev-mode client quick-play, dedicated-server generation, and seam checks on all dimensions.
