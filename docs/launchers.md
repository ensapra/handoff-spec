# For launcher authors

What a launcher does with `handoff.json`, in order.

## Finding the file

| Where the game is | Read |
| --- | --- |
| Desktop folder or zip | `handoff.json` at its top |
| AppImage | `/handoff.json` inside the image |
| macOS `.app` | `Contents/Resources/handoff.json` |
| Installed Android app | `assets/handoff.json` of its APK |

Validate it against [`schema/handoff.schema.json`](../schema/handoff.schema.json) and ignore fields you don't know. To test your import, use the fake build in [`testing/`](../testing).

## Setting up

For each entry in `files`:

1. Ask the player for the file (or find it in their library), matching `extensions`.
2. If `sha256` is listed, refuse a file that matches none of them.
3. Run its `import` command with the file.

Then run `ready`, if the game has it: exit 0 means Play can be offered; exit 5 lists the `files` ids still missing.

## Playing

1. Before: if you have a newer save than the device, restore it (below).
2. Start `launch.program` with `launch.args` (+ `games[].args`, + `rom_args` for an emulator, + the player's chosen `launch.options`). Set `HANDOFF=1`.
3. After it exits: collect the saves (below) and upload them. On Android you can't always see the game exit: listen for the `handoff_closed` notice when the game has `close_notice` ([android.md](android.md)), and treat exit code `6` (busy) from any command as "still running, try later".

## Saves

- **Check first (optional):** run `saves.info` when the game has it. If `modified` and `size` match your last copy, nothing changed and you can skip the export.
- **Collect:** run `saves.export` into a temporary file. Exit code 2 means there are no saves yet.
- **Restore:** check the archive is a valid ZIP within the limits, then run `saves.import`.
- **No `saves`:** tell the player saves aren't synced; never skip silently.

The archive is opaque: store, compare and upload it as one file, and keep backups. Never delete the only copy. When two copies differ, the newest export usually wins, or ask the player.

`settings.export` / `settings.import` work the same way for the player's settings: back them up with the saves, and offer to bring them along when the player sets the game up on another device.

With `same_on_all`, one save serves every platform. Without it, keep each platform's saves apart.

## Commands

Desktop: run `launch.program` with the command's arguments, no shell, 60-second limit, read the exit code. Android: see [android.md](android.md). Result codes are in [SPEC.md](../SPEC.md#5-commands).

## Being a good citizen

- Treat `handoff.json` as untrusted input ([security.md](security.md#handoffjson-itself)).
- Don't add launcher-specific fields to games' files. Keep your own data in your own files.
- Report spec gaps as issues so every launcher gets the fix.
