# Dueley

Dueley is Tuni's 1v1 Minecraft gear-race plugin: two players get their own copy of the same seed, have an hour to gather gear, then fight in an arena with a shrinking border. "Tuni" is the owner's name.

Stack decision: Paper plugin for Minecraft **26.2** (Java 25, Maven, `paper-api` 26.2). Gameplay and commands: `README.md`. Code lives in `src/main/java/dev/dueley/` (`GameManager` runs the match; `world/` makes the lobby, game worlds and arena; `menu/` is the seed selection screen).

There is also a **Fabric mod** version in `fabric/` (Gradle + Loom, Fabric API, Fantasy, sgui; server-side only so joining players need no mods). The Paper plugin and the mod should behave the same (known platform differences are listed in `fabric/README.md`). Tuni may ask for a change in the mod only: then the mod is ahead, and every such change gets an entry in `docs/PLUGIN_PORT_LOG.md` with everything needed to port it to the plugin later. When one is ported, move its entry to the log's Ported section.

Idea board: `docs/IDEAS.md`. Whenever Tuni mentions an idea or asks to save one, add it there (one line), keep the Next up / Ideas / Done sections current, and commit it.

## Working model: architect + subagents

The main Claude session acts as **architect and orchestrator**: it plans, breaks work down, writes briefs, reviews results for consistency, and handles git. All real work (coding or design) is delegated to subagents.

Subagent model selection:

| Task type | Model | Effort |
|---|---|---|
| Default (most coding/design work) | Opus 5.5 | medium |
| Complex (architecture, tricky systems, cross-cutting changes) | Opus 5.5 | high |
| Small, well-defined (single-file fixes, boilerplate, tests, docs) | Sonnet 5.5 | high |

## Testing

Build with `mvn package` (needs Java 25). Fabric mod: `cd fabric && ./gradlew build` with `JAVA_HOME` pointing to Java 25. Test on a real Paper 26.2 server: drop `target/Dueley-*.jar` into `plugins/`, use offline mode + RCON, and drive two players with bots. Admin shortcuts: `/dueley time <seconds>` skips the gather phase, `/dueley stop` aborts a game. When teleporting players from the console, use `execute in <world>` or `execute as <player> at @s`; a bare console `/tp` sends them to the default world.

Test setup tips: Java 25 isn't preinstalled in cloud sessions (install a JDK 25, e.g. to `/opt/jdk-25`). Bots: mineflayer only knows up to 26.1, but runs on 26.2 with `MC_PROTO=776 node ...`. Fabric test server: start it with `java -Dfabric.gameJarPath=server.jar -jar .fabric/server/fabric-loader-server-*.jar nogui` (the normal launcher needs launchermeta.mojang.com; Loom caches the server jar in `~/.gradle/caches/fabric-loom/26.2/`). Screenshots: Loom's `runClient` dev client (offline) works under Xvfb with Mesa llvmpipe, driven with xdotool.
