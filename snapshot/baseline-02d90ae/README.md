# TerraWeave A-prime S2-47 + Q1 — independent LOCAL Git baseline

Research/HOLD, not an installable terrain-generation mod. Initial exact imported commit:
d3298f4cf2e1fda6e6a07ac95a62722a1da74245 (167 original files, 5,373,526 raw bytes; import manifest SHA256 654059a912f96831437c2021d85ccbb73c739f6c35deddedd0672ecdf5103e09).
This second commit only wires the standalone Q1 diagnostic source-set to the canonical core; it does not change any geological, hydrological, checkpoint, fixture or verification source. No remote exists. Keep both original archives and previous full game projects separately; see ARTIFACTS.lock.

## Boundaries
- payload/src/core: authoritative 36 Java sources; no duplicate Q1 core, no Minecraft or JNA API.
- payload/src/research, payload/src/verification: 7 and 51 distinct role sources; 43 fixtures are exact regression **inputs**, including locked log files and deliberately invalid Java. Do not mass-ignore or change them.
- optional-windows: exact optional trusted checkpoint platform provider/tests; not compiled into pure Q1 core without separate approved work.
- q1: one diagnostic @Mod entry, independent ID, exact compatibility target, no world preset, dimension, biome, registry mutation, generated terrain/water, save changes or old mod binaries.
- reference/frozen46: previous lock/report/metadata/static checker only; full old payload remains external in exact original 46 archive. Do not claim this small reference is a complete old release.

## Verification
Use Java 21 only; set JAVA_HOME and PATH to an existing verified JDK. From repository root:
- Pure locked compile and byte comparison: python -B payload/research_entry.py build --payload payload --out <new external output directory>
- Full original 47 gates on verified Linux/POSIX provider only: same command with --gates. Do not bypass Unix-specific tests on bare Windows. On Windows, use optional-windows/RUN-WINDOWS-OPTIONAL.ps1 with the exact existing JDK/JNA/JNA-platform parameters; output is a new repro directory excluded from Git. Use genuine platform evidence, not fake pass.
- q1/RUN-OFFLINE-Q1.ps1 -Jdk <existing JDK root> -GradleBat <existing Gradle 8.9 executable> -MappedArtifactDirectory <verified existing MC target artifact directory>. It verifies the one canonical source lock, cleans only q1/build, copies only four SHA-pinned pre-generated mapping dependency JARs, and offline assemble excludes createMinecraftArtifacts. No new download/installation, game/EULA or user save. Current toolchain MC1.21.1 NeoForge21.1.268 ModDev1.0.24 Parchment2024.11.17. Q1 source-set refers ../payload/src/core, not any prior TerraWeave JAR.
- q1/evidence/classpath.init.gradle is reproducible witness code, not a test result. Runtime loader, actual usable world, actual terminal water/terrain, client, FULL/NBT, compatibility and performance are separate NOT_RUN gates.
- Original verify-transition.py still needs a complete prior 46 payload from its pinned external archive. Do not alter historical tests to make them pass.
No generated artifacts, dependency caches, save data or large historical evidence tracked. Use exact artifact references for rollback and deliver evidence outside this Git tree.

## Handoff 0001
Main: Dot TW001. First independent TW002 mobile exercise is restricted to a new, non-overlapping tools/q1-artifact-gate/ folder, two verification Python scripts, README and small scoped test receipts; no edits to existing core, Q1, configuration, fixtures, global rules or root protocol, no remote writes. Submit a proposal/diff for review; do not merge yourself. No production release is authorized by this baseline.
