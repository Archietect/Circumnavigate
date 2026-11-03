# 0.8.0+26.3

- Started the Minecraft 26.3 Fabric port.
- Updated to Fabric Loader 0.19.5, Fabric API 0.165.2+26.3, Loom 1.19-SNAPSHOT, Gradle 9.7.1, and Java 25.
- Disabled Sodium and Iris compatibility mixins pending a dedicated port.
- Removed stale intermediary interface metadata from the mod descriptor.
- Corrected wrapped player and vehicle travel deltas before movement statistics and exhaustion are applied.
- Wrapped farmland water probes so nearby water across a world seam is detected.
