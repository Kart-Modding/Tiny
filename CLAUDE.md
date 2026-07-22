# CLAUDE.md

**Never commit unless the user explicitly tells you to, in this conversation, to your face.** No "I'll go ahead and commit this" on your own initiative — always ask first, every time, regardless of what earlier turns did.

**Never write comments in code.** No inline comments, no doc comments, no block comments — in Java, Gradle, JSON, or anything else in this repo. If you see a comment while editing a file, remove it.

## Project shape

Fabric mod "Tiny" (`mod.id = tiny`), a simple, lightweight client-side mod for changing your height.

- Single Minecraft version target: `26.2` (`deps.minecraft` in `gradle.properties`). No multi-version overlay (no Stonecutter) — one Gradle build, one source set.
- `build.gradle.kts` — standard Fabric Loom build, Java 25 toolchain (Adoptium), publishes to Modrinth/CurseForge via `mod-publish-plugin`.
- `gradle.properties` — all mod metadata and dependency versions (`mod.id`, `mod.name`, `mod.version`, `deps.*`).
- `src/main/java/com/github/kd_gaming1/tiny/` — mod source, package `tiny`.
- `src/main/resources/fabric.mod.json`, `tiny.mixins.json`, `assets/tiny/` — mod resources.

## Local environment (already set up)

- Gradle 9.5.1 requires the daemon JVM itself to be 17+. Temurin JDK 21 is installed and set as `JAVA_HOME` (User env var, since this machine has no admin rights for Machine-scope).
- Java 25 toolchain is auto-fetched by the Foojay resolver.
