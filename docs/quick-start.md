# Quick start

## Ports

1. **Write `handoff.json`** and put it next to your program in every build (Android: `app/src/main/assets/handoff.json`).

   ```json
   {
     "$schema": "https://raw.githubusercontent.com/ensapra/handoff/main/schema/handoff.schema.json",
     "handoff": 1,
     "name": "My Port",
     "kind": "port",
     "systems": ["n64"],
     "launch": {
       "program": { "windows": "MyPort.exe", "linux": "MyPort.AppImage", "macos": "MyPort.app", "android": "com.example.myport" }
     },
     "files": [
       { "id": "game", "type": "game", "label": "Your copy of the game", "extensions": ["z64"], "sha256": ["…"], "path": "{install}/game.z64" }
     ],
     "saves": { "paths": { "desktop": ["{data}/saves"] } }
   }
   ```

   That's enough on desktop. Save paths a launcher can reach are all it needs.

2. **Android, or saves in private storage:** add commands.

   ```json
   "saves": {
     "paths": { "desktop": ["{data}/saves"] },
     "same_on_all": true,
     "export": ["--export-saves", "{file}"],
     "import": ["--import-saves", "{file}"]
   }
   ```

   Then handle them with the template for your engine:

   | Engine | Template |
   | --- | --- |
   | Android (any engine) | [`templates/android/`](../templates/android) |
   | C / C++ (SDL, raylib, plain) | [`templates/c/handoff.c`](../templates/c/handoff.c) |
   | Godot 4 | [`templates/godot/handoff.gd`](../templates/godot/handoff.gd) |

3. **Need a BIOS or keys on Android?** Give the file an `import` command the same way:

   ```json
   { "id": "bios", "type": "bios", "system": "gba", "label": "GBA BIOS", "sha256": ["…"], "import": ["--import-bios", "{file}"] }
   ```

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
  "paths": { "desktop": ["{config}/emu/saves"], "android": ["{storage}/emu/saves"] },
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
