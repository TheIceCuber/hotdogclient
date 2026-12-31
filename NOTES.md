# Handoff notes (read before changing anything)

## Status
- Blood Timer 1.0 worked well in game (user, 2026-12-31).
- 2.0 turned it into Hotdog Client, a general personal mod (the user and maybe a few friends).
  2.0 has NOT been built against Minecraft or tested in game yet.

## Part 2, agreed with the user, not built yet
In-game run history: real/tick/lag time, floor, score, deaths (who), puzzles and crypts (who),
splits (blood open, blood done, boss entry, boss kill, skip result), personal bests per floor with
a new-PB message, per-player secrets and rooms cleared (solo and shared, like NoammAddons), session stats.
Teammate secrets: only if readable from Odin / NoammAddons chat output; otherwise skip. Do not use
their private API servers. Rooms need map-item reading (see NoammAddons ClearInfoUpdater, HotbarMapScanner).
Unchecked option: /secretcount may list teammates' lifetime totals.

## What the user wants
- Every feature, and the whole mod, can be toggled. Toggling never erases settings.
- HUD elements can be moved, scaled, recoloured. Settings grouped by category.
- Blue and black theme. New features get added on request.
- Nothing unnecessary; never drop functionality without saying why.
- Ideas and questions before files.

## Adding a feature
Config field(s) -> HudId entry (if on screen) -> text in Hud.live and Hud.sample -> category in ui/MenuScreen.

## Keep working
- Don't break existing commands or config.json field names.

## Build
- The assistant's workspace cannot download Minecraft, Fabric or Maven libraries. Game calls are checked
  against Odin and NoammAddons source; logic and screens are tested against hand-written stand-ins.
- The user's GitHub repo holds blood-timer.zip (same name each time) plus .github/workflows/build.yml at
  the root, which unzips it into blood-timer/ and builds. Keep that zip and folder name.
- `Gui.hud.chat` is private: use `gui.hud.getChat()`.
- Typed text needs the game's EditBox on 26.3.
