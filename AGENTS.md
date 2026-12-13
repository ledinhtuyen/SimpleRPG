# Repository Guidelines

## Project Structure

- The Java desktop game starts in `src/game/Launcher.java`. Packages separate the game loop (`core`), gameplay (`entity`, `world`), presentation (`screen`, `gfx`), and sound (`audio`).
- The HTML5 Canvas version starts in `web/index.html`. Look under `web/js/` for scripts such as `screens.js`, `entities.js`, and `world.js`.
- Desktop assets live in `res/`; browser assets live in `web/res/` and `web/audio/`. Check `web/js/manifest.js` when adding or renaming assets. Keep attribution and license information in `res/` up to date.

## Build and Run

Run commands from the repository root. Desktop development requires JDK 8 or newer.

- `bash run.sh` compiles Java sources into `bin/` and starts the game. On Windows, use `run.bat`.
- `java -cp bin game.Launcher` reruns the last desktop build without recompiling.
- `python3 -m http.server 8000 --directory web` serves the browser version at http://localhost:8000/. No bundling step is needed.

## Coding Style

Match the surrounding indentation: tabs in Java and two spaces in JavaScript. Use PascalCase for classes, camelCase for methods and variables, and UPPER_SNAKE_CASE for constants such as `MAX_HP`. Preserve UTF-8 encoding for Vietnamese text. No repository-wide formatter or linter is configured.

## Testing

There is no automated test suite or coverage threshold. Manually test each affected version. Start a run, check movement and collisions, select an upgrade, and verify that the exit opens after the wave ends. For browser changes, check the console and network panel for errors or missing assets.

## Commits and Pull Requests

Use the persistent `develop` branch for all changes. Commit relevant files there and push to `origin/develop`. After each push, run `gh pr list --head develop --base main --state open`. If a PR exists, update both its title and description with `gh pr edit` to cover all changes since the last merge. Create a PR only when the check confirms none is open.

Recent commits use short, descriptive subjects in English or Vietnamese without a fixed prefix. Name the visible change, for example, `Show exit arrows after the final wave`.

In pull requests, describe the behavior change, link related issues, and list the versions and scenarios tested. Include screenshots for visual changes and explain any intentional differences between desktop and browser behavior.
