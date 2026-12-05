# Pick Up Stations - Hytale 0.7.x and 0.8

A mod by **MugHeadStudios** (`MugHeadStudios:PickUpStations`).

![Pick Up Stations icon](distribution/icon.png)

## Public listing

The [CurseForge submission materials](distribution/curseforge.md) include the
project description, listing artwork, and release checklist.
[Watch the Pick Up Stations gameplay demo on YouTube](https://www.youtube.com/watch?v=ZBT6HiIO57Q).
[Pick Up Stations on CurseForge](https://www.curseforge.com/hytale/mods/pick-up-stations)
version 1.1.0 detects workstations by Hytale's bench component, so stations from
other mods that use it can be picked up too.
The mod and original artwork are [All Rights Reserved](LICENSE).

A server-side Java plugin with a small asset pack: **crouch and interact with a
closed workstation** to pick it up, keeping its stored state. The default
controls are **CTRL + F**. By default you carry the intact station in your
hands, with its original appearance and saved block data, including its upgrade
tier and upgrade materials. Release crouch, aim at a valid placement location
and use **Secondary / right-click** to put it down before lifting another.
Supported stations explicitly enable Hytale's placement preview rather than
using its conditional default visibility. This applies to both carried stations
and station items; other blocks and the normal placement restrictions are
unchanged. Pickup does not play block-shattering particles or breaking sounds.
**F / Interact while not carrying a station opens it** as normal. Crouching +
Interact picks it up instead.
Pickup accounts for queued crouch updates and uses the station selected by the
interaction, so remote players do not depend on the server's last processed
crouch state or aim. The five-block pickup limit still applies.

While aiming at a station within pickup range, a prompt appears beneath the
normal open hint: **Crouch + Interact to carry station** by default, or
**Crouch + Interact to pick up station** in Inventory mode.
This is a single centered text line, without keycap boxes or icons. Selecting
Secondary changes the action name in the hint to **Secondary**.
The hint names actions rather than physical keys, so it does not display incorrect
default keys when controls are rebound. The default bindings are CTRL for Crouch,
F for Interact, and right-click for Secondary.
The hint remains visible while standing or crouching; pickup still requires
crouching. Looking away or moving out of range hides it; the normal open hint
is unchanged. While carrying, the prompt instead shows
**Release crouch; use Secondary to place station**. The placement hint stays
visible until you put the station down.

## Supported stations

A block is supported when it has an item form and declares Hytale's workstation
(`BenchBlock`) data, whatever its ID. That includes workstations added by other mods,
provided they use the vanilla `BenchBlock` component (1.0 only accepted `Bench_*` IDs).
Against Hytale 0.7.7 the vanilla set is
16 stations (53 block variants, including upgraded tiers and states):

- Alchemy, Arcane, Armory, Armour, Builders, Campfire, Cooking, Farming,
  Furnace, Furniture, Loom, Salvage, Tannery, Trough, Weapon and Workbench
  (`Bench_WorkBench`).

`Bench_Abilities`, `Bench_Lumbermill` and `Bench_Memories` do not declare
workstation data in 0.7.7, so they are not affected. Chests, barrels and other
containers are not affected either (use Pick Up Chests for chests). The list is
detected from the installed game assets when the server starts, so it follows
whatever stations a given Hytale build defines. No new recipes, client patching
or external libraries are needed.

### Server options (`StationSupport.json`)

The plugin reads `StationSupport.json` from its data folder (typically
`mods/MugHeadStudios_PickUpStations/`) and tries to write the defaults there on start.
If it isn't there, create it:

```json
{ "BenchPrefixOnly": false, "BlockedIds": [] }
```

- `BenchPrefixOnly: true` restores the 1.0 rule (only `Bench_*` items).
- `BlockedIds` lists item or block ids that must never be picked up.

## Personal settings and carry mode

Run **`/pickupstations`** to open the game-styled settings panel. Every player
can use it without operator permissions. Changes apply immediately and are saved
with that player's character data on this world/server, including across restarts.

- **Inventory** (optional): puts the station in an empty hotbar/storage slot as
  its normal item, with the station's data attached. You can continue collecting
  items and carry several station items.
- **Carry in hands** (default for players without saved settings): uses Hytale's
  native carried-block system, not an item selected in the hotbar. Carry one
  station at a time, including with a full inventory, and place it using the
  game's native carried-block preview and placement.
  Release crouch and use Secondary (right-click by default) to place it.
  The crouched pickup gesture never places or replaces the station you are holding.
  Other station pickups, automatic ground loot, interactive item pickups,
  throwing, tool use and manual item dropping are blocked until you put it down.
  Placement restores its data and immediately unlocks normal item collection.
- **Crouch + Interact** (default): CTRL + F with default controls.
- **Crouch + Secondary**: CTRL + right-click with default controls. In this mode
  F/Interact opens stations even while crouching.

The hint shows the selected action and says **"to carry station"** in carry mode.
Change the physical keys through Hytale's **Controls** settings; the mod follows
those bindings rather than hard-coding CTRL, F or a mouse button. It does not add
a separate arbitrary client keybind or change other mods' controls.

Put down a carried station before changing these settings; the panel refuses
changes while you are carrying one. Carrying uses Hytale's native carried-block
death and disconnect handling rather than silently converting the station to
inventory mode. Place valuable stations before logging out. Stored inventories
and their filters are not changed to implement the ground-loot restriction.

## Install in single-player (Windows)

1. Close your world and back up the save before trying a new mod.
2. Copy `build\PickUpStations-1.1.0.jar` into
   `%APPDATA%\Hytale\UserData\Mods`.
   Replace the existing JAR when updating. Remove any older `PickUpStations-1.0.0.jar`
   so only one copy is installed.
3. Start Hytale **0.7.x** or **0.8** (pre-release 0.8.0-pre.7 or later), enable **PickUpStations** in the world's mod list, and
   load the world. Restart the game if the newly copied mod is not listed.
4. Crouch and press Interact (default CTRL + F) at a closed station within five
   blocks. An empty hand works, as does holding an item. The plugin confirms
   pickup in chat. Use `/pickupstations` to choose Inventory mode or
   crouch + Secondary instead.
5. Release crouch and use Secondary (right-click by default) to place the carried
   station. If you chose Inventory mode, select the resulting station item in your
   hotbar and place it normally.

From PowerShell in this project, after building:

```powershell
$mods = Join-Path $env:APPDATA "Hytale\UserData\Mods"
New-Item -ItemType Directory -Force -Path $mods | Out-Null
Copy-Item ".\build\PickUpStations-1.1.0.jar" $mods -Force
```

Local builds automatically replace this JAR in your Hytale Mods directory;
the manual copy above is only needed when installing a separately supplied JAR.
You still need to enable the mod in your world's mod list.

## Install on a dedicated server

Stop the server, back up its universe, and put the production JAR in the
server's `mods` directory (relative to the server's working directory). Restart
the server. Its log should report `Enabled plugin MugHeadStudios:PickUpStations`.

The server must run Hytale 0.7.x or 0.8 (0.8.0-pre.7 or later) with Java 25. Players do not need to install a
separate client plugin. See the official
[Hytale Server Manual](https://support.hytale.com/hc/en-us/articles/45326769420827-Hytale-Server-Manual)
for server setup and general mod installation.

## Build

On Linux/macOS, `./build.sh --server-jar PATH [--check-server-jar PATH] [--assets-zip PATH] [--test]`
does the same compile, compile-check, package and native test steps as `build.ps1`
(without the Windows install step). The official server JARs are published at
`https://maven.hytale.com/release` and `https://maven.hytale.com/pre-release`
(`com.hypixel.hytale:Server`); `Assets.zip` still comes from your own Hytale install.

Requires **JDK 25**, including `java`, `javac` and `jar` on `PATH`, and a legally
installed Hytale 0.7.x or 0.8 server JAR. No Maven/Gradle installation or downloads are
required. The server and game assets are not bundled.

```powershell
.\build.ps1
```

By default, this uses the release installation under
`%APPDATA%\Hytale\install\release\package\game\latest`. For another installation:

```powershell
.\build.ps1 -ServerJar "D:\Hytale\Server\HytaleServer.jar"
```

The current release is **1.1.0**. Builds overwrite `build\PickUpStations-1.1.0.jar`.
After a successful build (and successful tests when using `-Test`), the script
also copies the production JAR to `%APPDATA%\Hytale\UserData\Mods`, creating
the directory if needed and replacing the existing `PickUpStations-1.1.0.jar`.
Close your world before building and reopen it afterward to load the update.
Copy failures fail the build rather than reporting a successful installation.
The plugin manifest declares support for `>=0.7.0 <0.8.0 || >=0.8.0-pre.7 <0.9.0`,
so one JAR runs on both the release (0.7.x) and pre-release (0.8) patchlines.
Hytale's version check excludes pre-releases from a plain `<0.9.0` range, hence the
second clause. 0.8 added a `ChunkGrid` first argument to the `UseBlockEvent.Pre` and
`BreakBlockEvent` constructors; `BlockEventCompat` picks the right constructor at
runtime. The build compiles against the release server and, when the pre-release
is installed, also compiles the sources against it (`-CheckServerJar`) so API
differences fail the build. Building against one patch release does not
independently verify every release in the declared range.

On Windows, `build.bat` runs `build.ps1` (arguments pass through, for example
`build.bat -Test` or `build.bat -NoInstall`). Installation also copies the JAR to
`%APPDATA%\Hytale\data\pre-release\Mods` when the pre-release is installed, and removes
any other `PickUpStations*.jar` from both Mods folders after backing it up to
`build\old-installed`.

`distribution\icon.png` is the master 400 x 400 listing artwork. Do not
overwrite it.

## Safety and limitations

- Inventory-mode pickup requires an empty hotbar/storage slot. It does not merge
  a station into an existing stack. A full inventory leaves the station untouched.
  Chat displays **"Make room in your hotbar or inventory first."** The same
  click cannot fall through to block placement or tool use after rejection.
- Close the station first; pickup is refused while anyone has it open.
- The plugin respects cancelled use events, world block-breaking restrictions,
  and a cancellable `BreakBlockEvent` before removing anything. Protection mods
  must actually implement these events; custom protection systems need their
  own compatibility testing.
- Station data uses Hytale's native `BlockHolder` item metadata and carried-block
  data, not a separate file or a server-memory lookup. Normal native block
  placement restores the data.
- Data is attached to the station item. Destroying that item destroys its data.
  Creative duplication copies it too; this is not an anti-cheat mod.
- **Place all picked-up stations before uninstalling the mod**, so their data is
  safely back in world blocks.
- Pickup follows Hytale's Crouch and selected Interact/Secondary bindings. If you
  rebind those actions, use your new bindings. Other actions are unchanged unless
  crouching and aiming at a station within five blocks, or already carrying a station.
- No special placement override is installed. Rotation, support, multi-block
  footprints, death drops and item movement follow Hytale's own behavior.
- Test on a disposable world before moving stations you have upgraded or that
  are processing items (for example a Furnace or Campfire). Keep backups and
  avoid third-party inventory tools that discard item metadata.

## Validation

```powershell
.\build.ps1 -Test
# If Assets.zip is not beside the Server directory:
.\build.ps1 -Test -ServerJar "D:\Hytale\Server\HytaleServer.jar" -AssetsZip "D:\Hytale\Assets.zip"
```

This compiles the production mod, then starts an isolated offline Hytale server
under `build\test-server`, bound only to loopback on an automatically allocated
port. It stops automatically after startup and does not load your existing
saves. After the tests pass, the production JAR is installed into your local
Hytale Mods directory, just like a normal build; the test JAR is not installed there.

The test plugin checks ECS/command registration, the detected station list
(Workbench included, chests and barrels excluded), both selectable crouch
gestures (rejecting standing and other actions), the Carry + Interact defaults,
native per-player settings serialization for all four combinations, preserved
existing unarmed bindings, native carry placement controls on station items,
always-visible placement previews without other placement changes, unchanged
native interactions/blocks, quiet no-drop pickup flags, queued remote crouch
input, click targets and the five-block range, empty-slot/full inventory
behavior, the carry pickup guard (no loot merging, filters preserved), hint
texts and layout anchors, and supported UI string escapes (Hytale UI does not
accept `\n` or `\t`).

Persistence checks set an upgrade tier and upgrade materials on every eligible
station variant and round-trip it through saved inventory items and saved
carried-block data; processing stations must keep their processing data.
An in-world test then places each base station in a disposable void world,
picks it up the same way the mod does (no items dropped), re-places it from the
saved item data and checks the tier and upgrade materials survived.
Results and server output are in `build\test-server`.
The test JAR is **not** the mod to install.

These are headless API/persistence tests, not an automated player/client test.
Before using a valuable save, manually verify:

1. With the default action, standing F/Interact opens a station and CTRL + F
   picks it up. Switch to Crouch + Secondary: F opens it in both stances and
   CTRL + right-click picks it up. Neither action picks up stations without crouching.
2. Test pickup empty-handed and while holding a block/tool, in both modes, with
   an upgraded Workbench: placement keeps its tier and crafting options.
3. Repeat for multi-block stations, interacting with different parts of them,
   and for a Furnace or Campfire with fuel and items in it.
4. A full inventory prevents Inventory-mode pickup; an open station or denied
   break permission prevents pickup in either mode.
5. Save/reload while holding a station item, then place and open it.
6. Check placement next to other blocks and your server's protection mods.
7. Aim at a station within five blocks while standing and crouching: check the
   pickup hint sits beneath the normal open hint at your resolution/UI scale.
   It must show Crouch and the selected action in either stance, but only pick
   up while crouching. Look away, move out of range and pick up the station to
   check the hint hides.
8. Open `/pickupstations` without operator permissions, select each combination,
   close/reopen the panel and reconnect/restart the world: your settings should
   persist independently from another player's choices.
9. Select Carry in hands, including with a full inventory. Pick up a station,
   try collecting ordinary ground loot and carryable dropped blocks, using
   tools, throwing/dropping items and picking up another station.
   These must be blocked without losing ground loot or altering your inventory.
   Place it in valid space: its data must be restored and loot collection
   must resume. Invalid/protected placement must leave the station in your hands.
10. On a disposable save, die or disconnect while carrying: recover the station
   and verify its data, with no duplicate left behind. Also check normal world
   shutdown/restart and world travel while carrying.
