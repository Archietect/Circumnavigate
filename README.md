# Circumnavigate for Minecraft 26.3

This is an experimental Fabric port of [FamroFexl/Circumnavigate](https://github.com/FamroFexl/Circumnavigate), a finite, tiled world wrapping mod.

## Build

Use JDK 25 and run `gradlew.bat build` on Windows or `./gradlew build` elsewhere.

## Port status

This port targets Minecraft Java 26.3, Fabric Loader 0.19.5, and Fabric API 0.165.2+26.3. The legacy Sodium and Iris compatibility mixins are disabled because they depend on 1.21 rendering internals. The port remains experimental until it builds and receives in-game validation.

## License and attribution

This project is derived from FamroFexl/Circumnavigate and remains licensed under [AGPL-3.0](LICENSE). Original contributors retain attribution for their work.
