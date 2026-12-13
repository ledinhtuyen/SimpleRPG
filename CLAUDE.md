# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Read `AGENTS.md` too: it holds the branch/PR workflow (work on `develop`, push to `origin/develop`, then `gh pr list --head develop --base main --state open` and `gh pr edit` the title and description of the open PR) and coding style (tabs in Java, two spaces in JS, UTF-8 Vietnamese text).

## Project

"Ninja Adventure – Truy Quét Yêu Quái": a top-down survivor-style action game (7 stages, wave fights, boss on stages 4 and 7) written **twice**: a Java 8 AWT desktop game (`src/`) and an HTML5 Canvas port (`web/`). UI text is Vietnamese; reply to the user in Vietnamese.

## Commands

- Desktop: `bash run.sh` (compiles `src/**/*.java` into `bin/` and launches `game.Launcher`); rerun without compiling: `java -cp bin game.Launcher`. Compile-only check: `javac --release 8 -nowarn -encoding UTF-8 -d /tmp/out $(find src -name '*.java')`.
- Web: `python3 -m http.server 8000 --directory web` (no bundler; plain `<script>` globals, so load order in `web/index.html` matters). Syntax check: `node --check web/js/*.js`.
- No test suite or linter. Verify manually: Playwright/Chromium against the web build (watch console errors); for Java, headless under `xvfb-run` with a small driver class that sets `Game.get().setScreen(new PlayScreen(new Run(...)))` and reads private fields reflectively. Never call `World.render` from a non-game thread (ConcurrentModificationException).
- Web deploy: Cloudflare Pages (project `ninja-adventure`, output dir `web`) auto-deploys from the production branch on push; no manual deploy step.

## Architecture

**Every gameplay feature must be implemented in both builds** and kept in sync: `web/js/*.js` mirrors the Java packages 1:1 (`upgrades.js`↔`entity/Upgrades.java`, `entities.js`↔`entity/{Player,Enemy,Mob,Projectile,…}.java`, `world.js`↔`world/*` + `entity/World.java`, `screens.js`↔`screen/*`, `core.js`↔`core/*`, `vfx.js`↔`gfx/Vfx*`). Tuning numbers (damage tables, tier odds, core values) are duplicated, so change both. When porting, keep Java overloads used by driver scripts (`Run(int)`, `Upgrades.apply(run, player, key, world)`).

- **Loop**: fixed 60 UPS, 1280×720 logical canvas (`Config`), `TILE=32`, art scaled ×2. `Game` owns the current `Screen` (Menu → Story → WeaponScreen → PlayScreen → EndScreen; `Codex` is an overlay).
- **PlayScreen** drives a stage as a state machine (intro → FIGHT waves → BREAK → CLEARED with guide arrows to the exit gate). It spawns packs from a ring outside the lit area, opens gates at ~70% of the wave dead, and shows the level-up/core card overlay (core mode when `run.pendingCore>0`, otherwise skill cards).
- **Run** is the per-game state that survives stages: chosen starting `weapon` (kept until the end), `build` (skill → level), `cores` (key → tier 0/1/2 = silver/gold/diamond), `pending`/`pendingCore` counters, score, hp.
- **Upgrades** is the data hub: weapon stat tables (`WSTAT`/`ws()`), evolutions (weapon L5/6 + partner passive), passives, cores, `Build.stats(run)` (aggregated multipliers: dmg, cd, area, crit, xp, thorns, revive, …), card selection (`choices`, `coreChoices` with level-based tier odds). Weapons are fired from `Player.updateWeapons`; all player damage goes through `World.hit` (crit roll and global multipliers) rather than `Mob.damage` directly.
- **Enemies**: `EnemyType` defines stats and a `Skill` (SLAM, SPORES, LUNGE, DETONATE, BLINK, HEAL, …); `Enemy` implements hunting/pathing, telegraphed windups, retaliation, enrage under 35% hp, and slime splitting. Bosses are `GiantSlime` / `RedSamurai`. Enemy hp scales with the stage index.
- **World generation**: `LevelGenerator` builds each stage image/collision from a `Theme`; `Stages` lists the 7 stage definitions (waves, roster, boss, dark-cave stages with limited light); `Gate` renders the small 1-cell exit gate (closed/open tiles crossfade).
- **Assets**: Ninja Adventure pack (CC0) in `res/` (desktop) and `web/res/` (browser); effects from PVFX Foundry, converted with `tools/pvfx_import.py`. Browser image list lives in `MANIFEST.images` in `web/js/manifest.js` — add new files there. Keep license/attribution in `res/` current.
- `highscore.txt` and `bin/` are git-ignored runtime output.
