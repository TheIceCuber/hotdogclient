# Hotdog Client (Fabric, Minecraft 26.3)

Needs Fabric Loader 0.19.5+ and Fabric API. Client side only.
Remove the old Blood Timer jar; Hotdog Client replaces it and copies its settings over.

**Not yet compiled against Minecraft or tested in game.**

## Commands
- `/hotdog` or `/hd` - menu (`/bloodtimer` still works)
- `/hotdog edit` - drag to move, scroll to resize, right click for colour
- `/hotdog cheats` - fake cheat list editor
- `/hotdog toggle` - whole mod on/off; settings are kept
- `/hotdog mark skip` or `mark noskip`, `/bty`, `/btn` - record how the skip went

## Features
**Blood room**: timer (real, tick or both), kill alert, finish message with spawn time, run log,
skip question, mage-only and hide-in-boss options.

**Lag**: on-screen total of time lost this run; end-of-run message with real time, tick time and lag;
warning when the server goes silent.

**Secrets**: live count of your own secrets; end-of-run line by type, plus the team total from the tab list.
It counts chest and essence clicks, secret item pickups and nearby bat deaths, only between
Mort's "Good luck." and the boss. Levers are not counted.
It can be off: a teammate's bat kill within 12 blocks, or a mimic chest, would count.

**Fake cheat list**: text only, does nothing. Own heading and lines, four preset packs, longest line first,
snaps to corners and edges.

**HUD**: every element can be moved, scaled, recoloured (swatches, hex, rainbow), given shadow or backing,
and saved in layout profiles.

## Build
GitHub Actions or `./gradlew build` with Java 25. Use the jar without `-sources` in its name.

## Blood room rules
- Start: the Watcher's first chat line. Stop: "You have proven yourself. You may pass."
- "Spawns done": "That will be enough for now."
- Kill alert: countdown ending 410 server ticks (20.5s) after the start, adjustable.

Settings and the run log live in `config/hotdogclient/`.
