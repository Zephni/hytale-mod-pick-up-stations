# CurseForge submission

## Project fields

- **Game:** Hytale
- **Name:** Pick Up Stations
- **Author:** MugHeadStudios
- **Summary:** Move workbenches and crafting stations, including from other mods, with their upgrades intact. Crouch + F to pick up; release crouch and right-click to place. Personal carry settings included.
- **License:** All Rights Reserved
- **Third-party distribution:** Allowed through CurseForge, for compatible launchers and clients.
- **Project type:** Mods (server plugin with included assets)
- **Category:** Quality of Life
- **Logo:** [icon.png](icon.png) (400 x 400 PNG; use the full square when cropping). This is the master listing artwork and must not be overwritten.
- **Gallery:** Screenshots are managed directly in CurseForge Media, not stored in Git
  (the local `carrying-station.png` is ignored).
- **Gallery title:** Carry a workstation without breaking it down
- **Gallery caption:** Carry a crafting station in your hands with a live placement preview, then release crouch and use Secondary to put it down with its upgrades intact.
- **Gallery video:** [Pick Up Stations - Gameplay Demo](https://www.youtube.com/watch?v=ZBT6HiIO57Q)
- **Source:** https://github.com/Zephni/hytale-mod-pick-up-stations
- **Issues:** https://github.com/Zephni/hytale-mod-pick-up-stations/issues

## Description

Rearrange your workshop without breaking down every station.

**Pick Up Stations** lets you crouch and interact with a closed workbench or
crafting station to lift it with its upgrades and stored state intact. Carry it
to its new home, release crouch, and use Secondary to place it down.

### Options

To open options, use `/pickupstations`. Options:

| Option Name | Option Values |
| --- | --- |
| Pick up controls | Ctrl + F / Ctrl + Right Click |
| Pick up mode | Hold in hands / Inventory |

### Gameplay video

<iframe src="https://www.youtube.com/embed/ZBT6HiIO57Q" width="560" height="314" allowfullscreen="allowfullscreen"></iframe>

[Watch the Pick Up Stations gameplay demo on YouTube](https://www.youtube.com/watch?v=ZBT6HiIO57Q).

You can also watch it in this project's Gallery tab.

### Features

- **Carry in your hands:** The default mode carries one station using Hytale's
  native placement preview, even when your inventory is full.
- **Keeps upgrades:** Stations keep their saved block data, including their
  upgrade tier and the materials used to upgrade them.
- **Optional inventory mode:** Store picked-up stations as items in free
  inventory slots, then place them like any other block.
- **Personal settings:** Use `/pickupstations` to choose your carry mode and
  either Crouch + Interact or Crouch + Secondary. No operator permission needed.
- **Native controls:** Follows your rebound Hytale actions. Default pickup is
  **CTRL + F**; default placement is **right-click after releasing crouch**.
- **All the workstations:** Supports the Workbench and the other vanilla crafting
  stations: Alchemy, Arcane, Armory, Armour, Builders, Campfire, Cooking,
  Farming, Furnace, Furniture, Loom, Salvage, Tannery, Trough and Weapon
  benches, including upgraded tiers. Stations are detected from Hytale's bench
  component, not their names, so stations added by other mods can be picked up
  too if they use that component.
- **Server options:** `StationSupport.json` in the mod's data folder can block
  specific station ids, or limit pickup to vanilla-style `Bench_` stations only.

This mod is for crafting stations only. It does not pick up chests, barrels, or
crates. For those, use
[Pick Up Chests](https://www.curseforge.com/hytale/mods/pick-up-chests).

### Controls

With Hytale's default key bindings:

| Action | Controls |
| --- | --- |
| Pick up a closed station | Hold **CTRL** (Crouch) and press **F** (Interact). |
| Place a station carried in your hands | **Release CTRL**, aim at a valid location, then **right-click** (Secondary). |
| Open a station normally | Press **F** without crouching. |
| Change your personal settings | Enter **`/pickupstations`** in chat. |

In `/pickupstations`, you can switch pickup to **Crouch + Secondary**
(**CTRL + right-click** by default). With that option selected, **F** opens
stations even while crouching.

You can also choose **Inventory** mode. Pick up the station using your selected
gesture, then select its item in your hotbar and place it normally.

Rebound keys work too: the mod follows Hytale's **Crouch**, **Interact**, and
**Secondary** actions rather than hard-coding these keys.

### Installation

Requires **Hytale 0.7.x, or 0.8 (0.8.0-pre.7 or later)**. Dedicated servers also require **Java 25**.

For single-player, put the release JAR in your Hytale `UserData\Mods` folder
and enable PickUpStations in the world's mod list. On Windows, this is normally
`%APPDATA%\Hytale\UserData\Mods`.

For a dedicated server, stop the server, put the JAR in its `mods` folder,
and restart. Players do not need a separate client plugin; the included assets
are supplied by the server.

### Before moving valuable stations

- Back up your world and test the mod on a disposable save first, especially
  with upgraded stations or ones that are processing items.
- Close the station before picking it up, and stay within five blocks.
- Put down a carried station before changing settings or logging out. Death and
  disconnect use Hytale's native carried-block handling.
- While carrying in your hands, collecting items and using tools are blocked
  until you place the station.
- **Place all picked-up stations before uninstalling this mod.**
- Protection systems must implement Hytale's relevant use/break events;
  compatibility with custom protection mods needs testing.

By **MugHeadStudios**. Not affiliated with or endorsed by Hytale.

## Release file

- **Upload:** `build\PickUpStations-1.1.0.jar` (not the test JAR)
- **Display name:** Pick Up Stations 1.1.0 - Hytale 0.7.x and 0.8
- **Release type:** Release
- **Supported game versions:** Select CurseForge's `0.7` tag, and the `0.8` tag
  (or the latest 0.8 pre-release tag, if that is listed separately). One JAR
  supports Hytale 0.7.x and 0.8.0-pre.7 or later.
- **Dependencies:** No external mod dependencies.

### Changelog

**1.1.0**

- Workstations are detected by Hytale's bench component, so stations from other
  mods that use it can be picked up.
- New server file `StationSupport.json`: block specific station ids, or go back
  to `Bench_` stations only.
- One JAR runs on Hytale 0.7.x and on 0.8 (0.8.0-pre.7 or later).

**1.0.0**

- Pick up closed vanilla workbenches and crafting stations without losing their
  upgrades or stored state.
- Carry in hands by default, with an optional inventory mode.
- Per-player carry and control settings through `/pickupstations`.
- Placement guidance hints and always-visible placement previews.

## Preparing and submitting

1. Use `distribution\icon.png` as the master listing artwork. Do not overwrite it.
2. Run `pwsh -NoProfile -File .\build.ps1 -Test` from the repository root.
3. Sign in at https://authors.curseforge.com/ and create a Hytale project.
4. Use the fields and description above, upload the logo and gallery image
   (`carrying-station.png`), add the video to the Gallery, and select All Rights
   Reserved. Keep the online description in WYSIWYG mode: its More toolbar >
   Insert/edit media control inserts the YouTube player directly beneath the
   Gameplay video heading. Do not replace it with a Markdown-only link.
5. Obtain explicit user approval before uploading a release or submitting the
   project for moderation.
6. Once approved by the user, select the supported game version and submit for
   moderation. Publication is not complete until CurseForge approves the project
   and file.

## Submitted project

TBD - not yet created or submitted.
