# Plugin port log

The Fabric mod (`fabric/`) is currently **ahead of the Paper plugin** (`src/`). This is a chain log of changes that were
made **only in the mod** and still have to be ported to the plugin, newest first. Each entry has everything needed to
port it: the exact behaviour and texts, the Fabric files that were touched, and hints for the Paper API.

When an entry is ported to the plugin, move it to **Ported** below with the date it was ported (and remove its
"mod only" notes from `fabric/README.md` and `README.md`).

## Not ported yet

### 2026-12-03 · Hoplitified mode

**Status:** not ported (Fabric mod only).

- 2026-12-03: recipes changed to Hoplite's real shaped recipes (the first version had shapeless placeholders:
  iron pickaxe + furnace, iron axe + log).

A second game mode next to the normal ("Vanilla") one: a starting kit with a special shovel, and two craftable special
tools with abilities. Worlds and everything else are unchanged.

#### 1. Mode toggle (seed menu)

- One shared setting `matchMode` in `GameManager`: `VANILLA` (default) or `HOPLITIFIED` (Fabric: enum `MatchMode` with
  display name and colour: Vanilla `<green>`, Hoplitified `<gold>`).
- Only changes in `LOBBY` (otherwise reply `<red>A game is already running.`). It is **not** reset when the game returns
  to the lobby: it stays for the next matches and is Vanilla again only after a server restart.
- Seed menu MAIN page, **slot 4** (top row, middle) shows the current mode; clicking it toggles:
  - Vanilla: `GRASS_BLOCK`, name `<green><b>Mode: Vanilla`, lore:
    ```
    <gray>A normal match: everyone starts
    <gray>with nothing and gathers it all.
    (empty line)
    <yellow>▶ Click to switch to Hoplitified
    ```
  - Hoplitified: `IRON_PICKAXE`, name `<gold><b>Mode: Hoplitified`, lore:
    ```
    <gray>Everyone starts with a kit:
    <dark_gray> • <white>Stone sword, pickaxe and axe
    <dark_gray> • <aqua>Trapper's Shovel <gray>(gravel → flint)
    <dark_gray> • <white>64 Steak
    <dark_gray> • <white>16 Oak Logs
    <gray>Craftable Hoplite items:
    <dark_gray> • <gold>Smelter's Pickaxe <gray>(raw iron + coal)
    <dark_gray> • <green>Lumberjack's Axe <gray>(flint + iron)
    (empty line)
    <yellow>▶ Click to switch to Vanilla
    ```
  - Both made with the existing `SeedMenu.item(...)` helper (no italics, every item flag hidden, so the pickaxe's
    attributes are hidden).
- On toggle: `UI_BUTTON_CLICK` sound for the clicker, broadcast
  `<white>{name}</white> <gray>switched the mode to {color}<b>{Mode}</b><gray>.` (e.g. "Alex switched the mode to
  **Hoplitified**."), then re-open the main menu (`openMainMenu`) for every online player who has the MAIN page open
  (players on the Good Seed page see it when they go back).
- The mode is used by whatever seed option is picked next (Random, Good, Custom). Good Seed still gives its compass.
- Where the mode is shown:
  - "How it works" item (slot 22): new lore line after the Players line: `<gray>Mode: {color}{Mode}`.
  - `/dueley info` (`describe()`): new line after `Mode: 1v1/Solo practice`: `\n<gray>Game mode: {color}{Mode}`.
  - Game start (the seed broadcast in `finishGeneration`): the line now ends with
    `... <dark_gray>({seed mode})</dark_gray> <dark_gray>|</dark_gray> <gray>Mode: {color}{Mode}`, e.g.
    "Seed: 123 (Random Seed) | Mode: Hoplitified".

#### 2. Starting kit (Hoplitified only)

Given in `placeParticipantAtSpawn` (right after the teleport, **before** the Good-seed compass, so the compass lands in
the slot after the kit; solo too; also when a participant is re-placed during the countdown). Hotbar slots 0–5:
stone sword, stone pickaxe, stone axe, **Trapper's Shovel**, 64 cooked beef, 16 oak logs. All plain vanilla items
except the shovel. Then the two Hoplite recipes are unlocked in the player's recipe book
(Fabric: `awardRecipesByKey`; Paper: `Player#discoverRecipes(List.of(key1, key2))`).

#### 3. Hoplite items

Every Hoplite item has a hidden marker; abilities check the marker, **never the name** (an anvil rename must not break
it). Fabric: `minecraft:custom_data` `{dueley_hoplite_item:"<id>"}`. Paper: PersistentDataContainer key
`dueley:hoplite_item` (`new NamespacedKey(plugin, "hoplite_item")`), string value `<id>`. No custom textures.
Names are bold + coloured + not italic; lore lines grey + not italic.

| id | Base | Name | Lore | Enchants | How to get |
|---|---|---|---|---|---|
| `trappers_shovel` | `DIAMOND_SHOVEL` | `<aqua><b>Trapper's Shovel` | `Gravel you mine with it` / `always drops flint.` | Efficiency V, Unbreaking X (unsafe level, `addUnsafeEnchantment`) | starting kit only, not craftable |
| `smelters_pickaxe` | `IRON_PICKAXE` | `<gold><b>Smelter's Pickaxe` | `Mined ores drop already smelted:` / `ingots and netherite scrap.` | none | shaped, see below |
| `lumberjacks_axe` | `IRON_AXE` | `<green><b>Lumberjack's Axe` | `Breaks the whole tree at once.` / `Sneak to break a single log.` | none | shaped, see below |

- Recipes (both shaped 3x3, `_` = empty; mirrored also works, as with every vanilla shaped recipe):
  ```
  Smelter's Pickaxe:        Lumberjack's Axe:
  raw_iron raw_iron raw_iron  flint iron_ingot iron_ingot
  coal     stick    coal      _     stick      iron_ingot
  _        stick    _         _     stick      _
  ```
  Plain `coal` (not charcoal) and `iron_ingot`. Neither pattern overlaps a vanilla recipe (the vanilla iron axe needs
  the flint corner empty, the vanilla iron pickaxe uses ingots, not raw iron).
- Recipe keys: `dueley:smelters_pickaxe`, `dueley:lumberjacks_axe` (there is **no** Trapper's Shovel recipe).
- Recipes only work while a Hoplitified match is in COUNTDOWN, GATHER or FIGHT; otherwise the result is empty.
  Vanilla recipes are not affected (the vanilla iron pickaxe and iron axe still craft plain tools, everywhere).
- Abilities work for players in **survival** (not creative; Fabric checks `GameType.SURVIVAL`), wherever they are.
  - **Trapper's Shovel**: gravel mined with it drops exactly 1 flint (instead of gravel/flint chance), even with Silk
    Touch or Fortune.
  - **Smelter's Pickaxe**: replace the item type of each drop, keeping the count (so Fortune still counts), using an
    explicit map (not a furnace lookup, so sand doesn't become glass): raw iron → iron ingot, raw gold → gold ingot,
    raw copper → copper ingot, ancient debris → netherite scrap, and the ore blocks themselves (Silk Touch): iron ore /
    deepslate iron ore → iron ingot, gold ore / deepslate gold ore / nether gold ore → gold ingot, copper ore /
    deepslate copper ore → copper ingot. Everything else (gold nuggets from nether gold ore, coal, sand, ...) drops
    unchanged. No extra XP.
  - **Lumberjack's Axe**: breaking a `#minecraft:logs` block (logs, wood, stems, hyphae; while **not** sneaking) also
    breaks every log connected to it in the 26-neighbourhood (diagonals too, any wood type), breadth-first from the
    broken log, at most **128** extra logs. Each extra log is broken as if the player mined it (normal drops with the
    axe's enchantments, 1 durability per log, Unbreaking applies, other protections apply). Before each extra log it
    checks that the held item is still the Lumberjack's Axe and that it survives one more point of damage; it stops
    before the axe would break (it ends with at least 1 durability left after the first log's own damage). Sneaking
    breaks just the one log. A re-entrancy guard keeps the extra breaks from triggering the ability again.

#### Fabric files touched

- `fabric/src/main/java/dev/dueley/fabric/MatchMode.java` (new): the mode enum.
- `fabric/src/main/java/dev/dueley/fabric/Hoplite.java` (new): marker key and ids, the kit and the Trapper's Shovel item,
  recipe keys, `craftingAllowed()` gate, `modifyDrops` (Smelter/Trapper), `fellTree` (Lumberjack, via
  `PlayerBlockBreakEvents.AFTER` and `ServerPlayerGameMode#destroyBlock`).
- `fabric/src/main/java/dev/dueley/fabric/mixin/BlockMixin.java` (new): changes the result of `Block.getDrops(state,
  level, pos, blockEntity, entity, tool)` (what `playerDestroy` drops).
- `fabric/src/main/java/dev/dueley/fabric/mixin/ShapedRecipeMixin.java` (new): `ShapedRecipe#matches` returns
  false for recipes whose result carries the marker unless `craftingAllowed()`.
- `fabric/src/main/resources/data/dueley/recipe/smelters_pickaxe.json`, `lumberjacks_axe.json` (new): the recipes, with
  the result's name, lore and marker as item components.
- `fabric/src/main/java/dev/dueley/fabric/GameManager.java`: `matchMode` field, `matchMode()`, `toggleMatchMode()`, kit in
  `placeParticipantAtSpawn`, `modeText()` in the seed broadcast, "Game mode" in `describe()`, passes the mode to the menu.
- `fabric/src/main/java/dev/dueley/fabric/menu/SeedMenu.java` (`SLOT_MODE = 4`, `modeItem`, mode line in "How it works",
  `openPage`) and `menu/MenuListener.java` (slot 4 → `toggleMatchMode`).
- `fabric/src/main/java/dev/dueley/fabric/DueleyMod.java` (`Hoplite.register()`), `fabric/src/main/resources/dueley.mixins.json`.

#### Paper porting hints

- `GameManager`: add the field/toggle as above; `openMainMenu` (line ~311) passes the mode to `SeedMenu.main(...)`;
  kit in `placeParticipantAtSpawn` (line ~682) before `p.getInventory().addItem(trackerCompass(w))`; mode text in the
  seed broadcast in `finishGeneration` (line ~673) and in `describe()` (line ~1180).
- `SeedMenu.main(...)`: `inv.setItem(4, modeItem(mode))`; `MenuListener`: slot 4 on the MAIN page → toggle.
- Recipes: `Bukkit.addRecipe(new ShapedRecipe(new NamespacedKey(plugin, "smelters_pickaxe"), result)` with
  `shape("RRR", "CSC", " S ")`, `setIngredient('R', Material.RAW_IRON)`, `'C'` → `COAL`, `'S'` → `STICK`; for the axe
  `shape("FII", " SI", " S ")`, `'F'` → `FLINT`, `'I'` → `IRON_INGOT`, `'S'` → `STICK`. Register in `onEnable`.
  Build the results with Adventure names (`Msg.item(...)`-style, italic false), lore and the PDC marker.
- Gate: `PrepareItemCraftEvent` → if the recipe is a `Keyed` with namespace `dueley` and the game is not a Hoplitified
  match in COUNTDOWN/GATHER/FIGHT, `e.getInventory().setResult(null)`. (Crafters: `CrafterCraftEvent`, cancel too.)
- Smelter's Pickaxe / Trapper's Shovel: `BlockDropItemEvent` (has the player and the block state; the tool is the main
  hand item, which may already have broken: check `e.getPlayer().getInventory().getItemInMainHand()` before or remember
  it in a `BlockBreakEvent` at MONITOR). Replace each `Item` entity's stack type keeping the amount; for gravel with the
  shovel, keep one item entity and set it to 1 flint, remove the rest.
- Lumberjack's Axe: `BlockBreakEvent` (ignore cancelled, survival only, not sneaking, held item has the marker; the
  broken log is still in the world during the event, so skip it in the search), then for each connected log `player.breakBlock(block)` (fires its own `BlockBreakEvent`, drops with the tool, damages the
  tool: hence the re-entrancy guard, a static boolean set around the loop). Check durability before each block via
  `Damageable#getDamage()` vs `getMaxDamage()`. On Paper the event fires **before** the original log's own tool damage
  (like Fabric's AFTER event did), so keep 1 point in reserve: stop when `damage + 2 >= maxDamage`.
- Docs: move the "Hoplitified mode" section from `fabric/README.md` into `README.md`, drop the "mod only" notes.

#### Open points

- Ancient debris → netherite scrap is in the Smelter map as specified, but the Smelter's Pickaxe is iron and an iron
  pickaxe can't mine ancient debris, so it never triggers. Decide whether that's fine.
- The Lumberjack's Axe doesn't distinguish natural trees from placed logs (by design for now).

## Ported

(none yet)
