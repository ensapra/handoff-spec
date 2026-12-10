# Game Handoff specification, draft 0.1

`handoff.json` tells any launcher how to start a game or emulator, which files the player brings, and where the saves are, on every platform. A launcher reads it and works with no per-game code.

Handoff is independent and decentralized: each game ships its own file inside its own build. There is no central catalog, registry, account, server or signing authority, and no launcher is special. Anyone can read it, write it, or build a launcher for it.

The key words MUST, SHOULD and MAY are used as in RFC 2119.

## 1. Where the file lives

| Build | Location |
| --- | --- |
| Windows, Linux, macOS zip or folder | `handoff.json` at the top, next to the program |
| AppImage | AppDir root (`/handoff.json`) |
| macOS `.app` | `Contents/Resources/handoff.json` |
| Android APK | `assets/handoff.json` |

Every build SHOULD ship the same file. On Android a launcher reads it from the installed app (`PackageManager.getResourcesForApplication(pkg).assets.open("handoff.json")`). The file is at most 256 KiB, UTF-8 JSON.

## 2. A complete example

```json
{
  "handoff": 1,
  "name": "Dusklight",
  "kind": "port",
  "systems": ["gamecube"],
  "launch": {
    "program": { "windows": "Dusklight.exe", "linux": "Dusklight", "macos": "Dusklight.app", "android": "com.example.dusklight" },
    "args": ["--fullscreen"]
  },
  "files": [
    { "id": "game", "type": "game", "label": "Your copy of the game", "extensions": ["iso", "rvz"],
      "sha256": ["…"], "path": "{data}/game.iso" }
  ],
  "saves": {
    "paths": { "desktop": ["{data}/saves"], "android": [] },
    "same_on_all": true,
    "export": ["--export-saves", "{file}"],
    "import": ["--import-saves", "{file}"]
  }
}
```

That's the whole format: six top-level fields, most optional. More examples in [`examples/`](examples).

## 3. Fields

### Top level

| Field | Required | Meaning |
| --- | --- | --- |
| `handoff` | yes | Format version, `1`. |
| `name` | yes | Name players see. |
| `kind` | yes | `port` (one game, or a few) or `emulator` (plays files of one or more systems). |
| `systems` | no | Consoles: what a port came from, what an emulator plays. Use the common ids in [systems.md](docs/systems.md) where one fits; any other lowercase id is allowed. |
| `launch` | yes | How to start it (below). |
| `files` | no | Files the player brings: the game, BIOS, firmware, keys (below). |
| `saves` | no | Where saves are, and/or commands to move them (below). Leave it out only when the game has no saves. |
| `games` | no | Several games in one release (below). |

### `launch`

| Field | Meaning |
| --- | --- |
| `program` | Per platform: `windows`, `linux`, `macos` (a path inside the build), `android` (the app's package name). A platform that's missing isn't supported. |
| `args` | Arguments for every start. |
| `rom_args` | Emulators: arguments to start one game, e.g. `["{rom}"]` or `["-e", "{rom}"]`. |
| `env` | Desktop only: extra environment variables. |

On Android:

- Without a game file, the launcher opens the app's launcher activity (`getLaunchIntentForPackage`).
- With a game file (`rom_args`), it sends `ACTION_VIEW` to the app's package with the file as the intent's data (`content://`, read permission granted). The app needs an intent filter for `ACTION_VIEW`, which most Android emulators already have.
- The filled-in arguments go in the string-array extra `args`.

Every start also sets the environment variable (desktop) or boolean extra (Android) `HANDOFF` to `1`.

### `files`

Each entry is one file the player provides.

| Field | Meaning |
| --- | --- |
| `id` | Short id, `a-z0-9-`, unique in the file. |
| `type` | `game`, `bios`, `firmware`, `key` or `other`. |
| `label` | What players see ("Your GBA BIOS"). |
| `system` | For `bios` / `firmware`: which console. |
| `extensions` | Accepted file extensions, without the dot. |
| `sha256` | Accepted hashes (any one matches). When present, the launcher MUST refuse other files. |
| `optional` | `true` when the game runs without it. |
| `path` | Where to copy it, when the launcher can write there (desktop, Android shared storage). |
| `import` | Command that takes the file and puts it in place (any platform). |

A launcher uses `import` when present, otherwise `path`. On Android, a private location needs `import`. Emulators that open the game file directly (via `rom_args`) don't list `game` here.

### `saves`

| Field | Meaning |
| --- | --- |
| `paths` | Save places per platform: `desktop` (all three), or `windows` / `linux` / `macos` to override it, and `android`. Folders, files, or a `*` in the last part. |
| `same_on_all` | `true` when every platform saves the same files, in the same number and order of places, so one save works everywhere. |
| `export` | Command that writes all saves into `{file}` as a [save archive](#5-save-archive). |
| `import` | Command that replaces the saves with the archive in `{file}`. |
| `per_game` | Emulators: `true` when `export`/`import` accept `{rom}` and handle one game's saves. |

A launcher uses `export`/`import` when present, and `paths` otherwise. Android `paths` MUST start with `{storage}`: private folders can only be reached with commands.

### `games`

For a release that holds several games (a series, or a port with DLC campaigns):

```json
"games": [
  { "id": "blue", "name": "Pokémon Blue", "args": ["--game=blue"], "files": ["rom-blue"] }
]
```

`args` are added to `launch.args` to start that game; `files` lists the `files` ids that game needs (others are shared). Commands get the game's id as `{game}`.

## 4. Placeholders

| Placeholder | Value |
| --- | --- |
| `{install}` | The build's folder (desktop). |
| `{data}` | A writable folder the launcher keeps for this game. |
| `{home}`, `{config}`, `{documents}` | The user's home, config (`%APPDATA%`, `~/.config`, `~/Library/Application Support`) and Documents folders. |
| `{storage}` | Android shared storage (`/storage/emulated/0`). |
| `{rom}` | The game file to play or whose saves to move. Desktop: a path. Android: `-`; when starting, the file is the intent's data, in a command it's the `rom` extra. |
| `{file}` | The file a command reads or writes. Desktop: a path. Android: `-`. |
| `{game}` | A `games[].id`. |

## 5. Commands

A command is an argument list (`export`, `import`, `files[].import`).

- **Desktop:** the launcher runs `launch.program` with the command's arguments only (not `launch.args`).
- **Android:** the launcher sends the action `handoff.action.COMMAND` to the app with `startActivityForResult`: arguments in the `args` extra, the file as the intent's data with a one-time read (import) or write (export) grant. Details and security in [docs/android.md](docs/android.md).

Rules:

1. Never while the game is running, and one command at a time per game.
2. No window, no sound. On Android only the one-time [Allow prompt](docs/security.md).
3. Done within 60 seconds.
4. Imports are atomic: new files under temporary names, then renamed. On failure the old files stay.
5. Export never changes the saves.

| Desktop exit code | Android result | Meaning |
| --- | --- | --- |
| `0` | `RESULT_OK` | Done. |
| `2` | `RESULT_FIRST_USER + 2` | Nothing to export yet. Not an error. |
| `3` | `RESULT_FIRST_USER + 3` | Not supported by this build. |
| `4` | `RESULT_FIRST_USER + 4` | The file is wrong (bad archive, wrong BIOS). |
| — | `RESULT_CANCELED` | The player didn't allow this launcher. |
| other | other | Failed. A message MAY go to stderr or the `error` extra. |

## 6. Save archive

A ZIP with one folder per save place, by its position in `paths`: `0/`, `1/`, … Files keep their path inside the place (`0/slot1.sav`) and their last-modified time.

- Entry names use `/`, never absolute, never `..`, never links.
- Saves only: no settings, caches, logs, keys or game data.
- At most 4000 files and 1 GiB uncompressed.

Both sides MUST validate an archive before using it. With `same_on_all`, an archive from one platform imports on every other.

## 7. Living next to other formats

`handoff.json` can sit beside a launcher's own file (such as `recomplauncher.json`). Launchers that read both decide themselves how to combine them. Handoff never refers to a specific launcher.

## 8. Versioning

Draft 0.1, open for feedback. At 1.0 the fields freeze: later versions only add optional fields. A breaking change means `"handoff": 2`.
