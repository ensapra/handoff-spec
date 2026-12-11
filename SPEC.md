# Handoff specification, draft 0.1

`handoff.json` tells any launcher how to start a game or emulator, and which commands hand files to it and back: the player's files in, saves in and out. A launcher reads it and works with no per-game code.

Handoff only uses commands, never paths. The launcher never reads or writes the game's folders; the game decides where everything goes. That's what makes the same file work on every platform, Android's private storage included.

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
  "version": "1.2.0",
  "homepage": "https://example.com/dusklight",
  "systems": ["gamecube"],
  "launch": {
    "program": { "windows": "Dusklight.exe", "linux": "Dusklight", "macos": "Dusklight.app", "android": "com.example.dusklight" },
    "args": [],
    "options": { "fullscreen": ["--fullscreen"], "windowed": ["--windowed"] }
  },
  "files": [
    { "id": "game", "type": "game", "label": "Your copy of the game", "extensions": ["iso", "rvz"],
      "sha256": ["…"], "import": ["--import-game", "{file}"] }
  ],
  "saves": {
    "same_on_all": true,
    "export": ["--export-saves", "{file}"],
    "import": ["--import-saves", "{file}"],
    "info": ["--saves-info"]
  },
  "settings": {
    "export": ["--export-settings", "{file}"],
    "import": ["--import-settings", "{file}"]
  },
  "ready": ["--ready"]
}
```

That's the whole format: a handful of top-level fields, most optional. More examples in [`examples/`](examples).

## 3. Fields

### Top level

| Field | Required | Meaning |
| --- | --- | --- |
| `handoff` | yes | Format version, `1`. |
| `name` | yes | Name players see. |
| `kind` | yes | `port` (one game, or a few) or `emulator` (plays files of one or more systems). |
| `version` | no | The build's version, as players should see it. |
| `homepage` | no | `https` link to the project page, where players find updates. |
| `systems` | no | Consoles: what a port came from, what an emulator plays. Use the common ids in [systems.md](docs/systems.md) where one fits; any other lowercase id is allowed. |
| `launch` | yes | How to start it (below). |
| `files` | no | Files the player brings: the game, BIOS, firmware, keys (below). |
| `saves` | no | Commands that move the saves in and out (below). Leave it out only when the game has no saves. |
| `settings` | no | Commands that move the game's settings in and out (below). |
| `games` | no | Several games in one release (below). |
| `ready` | no | Command that says whether the game has every file it needs (below). |

### `launch`

| Field | Meaning |
| --- | --- |
| `program` | Per platform: `windows`, `linux`, `macos` (a path inside the build), `android` (the app's package name). A platform that's missing isn't supported. |
| `args` | Arguments for every start. |
| `rom_args` | Emulators: arguments to start one game, e.g. `["{rom}"]` or `["-e", "{rom}"]`. |
| `options` | Standard switches a launcher can offer the player, each mapped to the game's own arguments (below). |
| `env` | Desktop only: extra environment variables. |
| `close_notice` | Android: `true` when the game tells the launcher it has closed (below). |

On Android:

- Without a game file, the launcher opens the app's launcher activity (`getLaunchIntentForPackage`).
- With a game file (`rom_args`), it sends `ACTION_VIEW` to the app's package with the file as the intent's data (`content://`, read permission granted). The app needs an intent filter for `ACTION_VIEW`, which most Android emulators already have.
- The filled-in arguments go in the string-array extra `args`.
- The launcher MAY add a `handoff_closed` extra: a `PendingIntent` it created for itself. A game with `close_notice` calls `send()` on it once, when the player has closed the game for good (its main activity is finishing). The launcher can then sync right away. A launcher MUST NOT rely on it: if the game is killed, nothing arrives. Desktop launchers don't need this, because they see the process exit.

`options` keys a launcher understands:

| Key | Meaning | `{value}` |
| --- | --- | --- |
| `fullscreen` | Start in exclusive fullscreen. | — |
| `borderless` | Start in a borderless window covering the screen. | — |
| `windowed` | Start in a normal window. | — |
| `language` | Start in this language. | a BCP 47 tag, e.g. `en`, `pt-BR` |

The launcher adds the chosen option's arguments after `launch.args`. Other keys MAY be added by later versions; launchers ignore keys they don't know.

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
| `import` | Required. Command that takes the file and puts it where the game needs it. |

Emulators that open the game file directly (via `rom_args`) don't list `game` here.

### `saves`

| Field | Meaning |
| --- | --- |
| `export` | Required. Command that writes all saves into `{file}` as a [save archive](#6-save-archive). |
| `import` | Required. Command that replaces the saves with the archive in `{file}`. |
| `info` | Optional. Command that describes the current saves without exporting them (below). |
| `same_on_all` | `true` when an archive exported on one platform imports on every other, so one save works everywhere. |
| `per_game` | Emulators: `true` when `export`/`import` accept `{rom}` and handle one game's saves. |

`info` answers with a small JSON object: on desktop printed to stdout, on Android in the `info` string extra of the result.

```json
{ "modified": "2026-12-10T21:30:00Z", "size": 48213, "files": 3 }
```

`modified` is when the newest save changed (or `null` when there are no saves), `size` the total bytes, `files` the number of save files. A launcher uses it to decide whether it needs an export at all.

### `settings`

Same shape as `saves`, for the player's settings (controls, video, audio, language), so a launcher can back them up and carry them to another device.

| Field | Meaning |
| --- | --- |
| `export` | Required. Command that writes the settings into `{file}` (a ZIP, layout up to the game). |
| `import` | Required. Command that replaces the settings with the ones in `{file}`. |
| `same_on_all` | `true` when settings exported on one platform import on every other. |

The game decides what counts as a setting. It SHOULD leave out anything tied to one machine (GPU, display mode, file locations, controller hardware ids) and never include saves, keys or game data. On import it keeps its current value for anything the file doesn't have or that doesn't fit this device.

### `ready`

A command that checks, without starting the game, whether every file it needs is in place (game file, BIOS, keys). Exit code `0` means ready to play. Exit code `5` means something is missing: the game prints `{"missing": ["bios"]}` (ids from `files`) to stdout, or puts them in the `missing` string-array extra on Android. A launcher runs it after setup and before offering Play.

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
| `{rom}` | The game file to play or whose saves to move. Desktop: a path. Android: `-`; when starting, the file is the intent's data, in a command it's the `rom` extra. |
| `{file}` | The file a command reads or writes. Desktop: a path. Android: `-`. |
| `{game}` | A `games[].id`. |
| `{value}` | The value of a `launch.options` entry, such as a language tag. |

## 5. Commands

A command is an argument list: `saves.export`, `saves.import`, `saves.info`, `settings.export`, `settings.import`, `files[].import`, `ready`. Every `export` and `import` takes a `{file}`; `saves.info` and `ready` don't.

- **Desktop:** the launcher runs `launch.program` with the command's arguments only (not `launch.args`).
- **Android:** the launcher sends the action `handoff.action.COMMAND` to the app with `startActivityForResult`: arguments in the `args` extra, the file as the intent's data with a one-time read (import) or write (export) grant. Details and security in [docs/android.md](docs/android.md).

Rules:

1. Never while the game is running, and one command at a time per game. Launchers SHOULD NOT send one then, and games MUST refuse one then with `6` (busy): a launcher can't always tell that the game is still running, especially on Android.
2. No window, no sound. On Android only the one-time [Allow prompt](docs/security.md).
3. Done within 60 seconds.
4. Imports are atomic: new files under temporary names, then renamed. On failure the old files stay.
5. Export never changes the saves or settings.

| Desktop exit code | Android result | Meaning |
| --- | --- | --- |
| `0` | `RESULT_OK` | Done. |
| `2` | `RESULT_FIRST_USER + 2` | Nothing to export yet. Not an error. |
| `3` | `RESULT_FIRST_USER + 3` | Not supported by this build. |
| `4` | `RESULT_FIRST_USER + 4` | The file is wrong (bad archive, wrong BIOS). |
| `5` | `RESULT_FIRST_USER + 5` | `ready` only: something is missing. |
| `6` | `RESULT_FIRST_USER + 6` | Busy: the game or another command is running. Nothing was changed; try again after it closes. |
| — | `RESULT_CANCELED` | The player didn't allow this launcher. |
| other | other | Failed. A message MAY go to stderr or the `error` extra. |

## 6. Save archive

A ZIP file. What's inside, and how it's laid out, is up to the game: it only has to import what it exported. Files SHOULD keep their last-modified time, so a launcher can show when a save was made.

- Entry names use `/`, never absolute, never `..`, never links.
- Saves only: no settings, caches, logs, keys or game data.
- At most 4000 files and 1 GiB uncompressed.

The launcher treats the archive as one opaque file (it stores, compares and uploads it whole) but MUST check it is a valid ZIP within these limits before importing it. The game MUST validate it again.

## 7. Living next to other formats

`handoff.json` can sit beside a launcher's own file (such as `recomplauncher.json`). Launchers that read both decide themselves how to combine them. Handoff never refers to a specific launcher.

## 8. Versioning

Draft 0.1, open for feedback. At 1.0 the fields freeze: later versions only add optional fields. A breaking change means `"handoff": 2`.
