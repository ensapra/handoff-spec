# Quick start

## Ports

1. **Write `handoff.json`** and put it next to your program in every build (Android: `app/src/main/assets/handoff.json`).

   ```json
   {
     "$schema": "https://raw.githubusercontent.com/ensapra/handoff-spec/main/schema/handoff.schema.json",
     "handoff": 1,
     "name": "My Port",
     "kind": "port",
     "systems": ["n64"],
     "launch": {
       "program": { "windows": "MyPort.exe", "linux": "MyPort.AppImage", "macos": "MyPort.app", "android": "com.example.myport" }
     },
     "files": [
       { "id": "game", "type": "game", "label": "Your copy of the game", "extensions": ["z64"], "sha256": ["…"],
         "import": ["--import-game", "{file}"] }
     ],
     "saves": {
       "same_on_all": true,
       "export": ["--export-saves", "{file}"],
       "import": ["--import-saves", "{file}"]
     }
   }
   ```

2. **Handle the commands** with the template for your engine. Each one parses the flags and calls your code: zip your saves into the file, unzip a file into your saves, copy an imported file where you need it.

   | Engine | Template |
   | --- | --- |
   | Android (any engine) | [`templates/android/`](../templates/android) |
   | C / C++ (SDL, raylib, plain) | [`templates/c/handoff.c`](../templates/c/handoff.c) |
   | Godot 4 | [`templates/godot/handoff.gd`](../templates/godot/handoff.gd) |

3. **Need a BIOS or keys?** Add them to `files` the same way:

   ```json
   { "id": "bios", "type": "bios", "system": "gba", "label": "GBA BIOS", "sha256": ["…"], "import": ["--import-bios", "{file}"] }
   ```

## Nice extras

All optional, all small:

```json
"version": "1.2.0",
"homepage": "https://example.com/my-port",
"launch": {
  "program": { "...": "..." },
  "options": { "fullscreen": ["--fullscreen"], "windowed": ["--windowed"], "language": ["--lang", "{value}"] }
},
"saves": { "...": "...", "info": ["--saves-info"] },
"settings": { "export": ["--export-settings", "{file}"], "import": ["--import-settings", "{file}"] },
"ready": ["--ready"]
```

- `options`: lets launchers offer fullscreen / windowed / language without knowing your flags.
- `saves.info`: print `{"modified": "...", "size": 123, "files": 2}` so launchers skip exports when nothing changed.
- `settings`: same as saves, for controls/video/audio, so players keep their setup on a new device. Leave out machine-specific values.
- `ready`: exit 0 when every needed file is in place, or exit 5 and print `{"missing": ["bios"]}`.

The templates already handle `--saves-info` and `--ready`; fill in the two functions.

## Emulators

Add how to open a game file, and what you play:

```json
"kind": "emulator",
"systems": ["gb", "gbc", "gba"],
"launch": {
  "program": { "windows": "emu.exe", "linux": "emu", "android": "com.example.emu" },
  "rom_args": ["{rom}"]
},
"saves": {
  "export": ["--export-saves", "{file}", "--rom", "{rom}"],
  "import": ["--import-saves", "{file}", "--rom", "{rom}"],
  "per_game": true
}
```

On Android, an emulator that already opens files from other apps (`ACTION_VIEW` with a `content://` link) needs nothing new to start games.

## Test it

```
MyPort --export-saves /tmp/saves.zip; echo $?; unzip -l /tmp/saves.zip
MyPort --import-saves /tmp/saves.zip; echo $?
```

Check your file against the schema with any JSON Schema tool, or let your editor do it through `$schema`.
