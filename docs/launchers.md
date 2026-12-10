# For launcher authors

What a launcher does with `handoff.json`, in order.

## Finding the file

| Where the game is | Read |
| --- | --- |
| Desktop folder or zip | `handoff.json` at its top |
| AppImage | `/handoff.json` inside the image |
| macOS `.app` | `Contents/Resources/handoff.json` |
| Installed Android app | `assets/handoff.json` of its APK |

Validate it against [`schema/handoff.schema.json`](../schema/handoff.schema.json) and ignore fields you don't know.

## Setting up

For each entry in `files`:

1. Ask the player for the file (or find it in their library), matching `extensions`.
2. If `sha256` is listed, refuse a file that matches none of them.
3. If `import` is set, run it as a command. Otherwise copy the file to `path`.

## Playing

1. Before: if you have a newer save than the device, restore it (below).
2. Start `launch.program` with `launch.args` (+ `games[].args`, + `rom_args` for an emulator). Set `HANDOFF=1`.
3. After it exits: collect the saves (below) and upload them.

## Saves

| The game has | Collect | Restore |
| --- | --- | --- |
| `saves.export` / `import` | run `export` into a temp file | validate, then run `import` |
| only `saves.paths` for this platform | zip the places yourself (same archive layout) | validate, unzip into the places atomically |
| neither | say saves aren't synced, never silently skip | — |

Comparing copies: each archive entry has its last-modified time, so you can tell which copy is newer per file, or use the newest file in each archive. Keep backups; never delete the only copy.

With `same_on_all`, one save serves every platform. Without it, keep each platform's saves apart.

## Commands

Desktop: run `launch.program` with the command's arguments, no shell, 60-second limit, read the exit code. Android: see [android.md](android.md). Result codes are in [SPEC.md](../SPEC.md#5-commands).

## Being a good citizen

- Treat `handoff.json` as untrusted input ([security.md](security.md#handoffjson-itself)).
- Don't add launcher-specific fields to games' files. Keep your own data in your own files.
- Report spec gaps as issues so every launcher gets the fix.
