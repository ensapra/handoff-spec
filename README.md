# Game Handoff

**One small JSON file that lets any launcher start a game or emulator, give it the player's files, and sync its saves, on Windows, Linux, macOS and Android.**

Put `handoff.json` in your build. Any launcher that supports Handoff can then play your game and sync its saves, without any code written for your game.

```json
{
  "handoff": 1,
  "name": "My Port",
  "kind": "port",
  "launch": {
    "program": { "windows": "MyPort.exe", "linux": "MyPort", "android": "com.example.myport" }
  },
  "saves": {
    "paths": { "desktop": ["{data}/saves"] },
    "export": ["--export-saves", "{file}"],
    "import": ["--import-saves", "{file}"]
  }
}
```

## Why

- **Works everywhere.** One file for every platform. Where a launcher can reach your saves (desktop, Android shared storage) it uses `paths`. Where it can't (Android private storage) it runs your `export` / `import` commands instead: you hand it a zip, it hands one back.
- **No storage permissions on Android.** Your saves stay in your app's private storage. The player approves a launcher once with one tap.
- **Independent and decentralized.** Each game ships its own file. No central catalog, server, account or signing authority, and no launcher gets special treatment.
- **Ports and emulators.** Emulators add how to open a game file (`rom_args`) and which systems they play.
- **Open or closed source.** The file ships in the build, not the source code.
- **Small.** Six top-level fields, most optional. A port without commands needs about ten lines.

## Start here

| You are | Read |
| --- | --- |
| A port or emulator developer | [Quick start](docs/quick-start.md) |
| Building a launcher | [SPEC.md](SPEC.md), [docs/launchers.md](docs/launchers.md) |
| Checking it's safe | [docs/security.md](docs/security.md) |

- [SPEC.md](SPEC.md): every field, placeholders, commands, the save archive.
- [docs/android.md](docs/android.md): starting games and running commands on Android.
- [docs/systems.md](docs/systems.md): common system ids.
- [schema/handoff.schema.json](schema/handoff.schema.json): JSON Schema, for editors and CI.
- [templates/](templates): copy-paste code for Android (Kotlin), C/C++ and Godot 4.
- [examples/](examples): a port, an emulator, and a port with BIOS and commands.

Point your editor at the schema for autocomplete:

```json
{ "$schema": "https://raw.githubusercontent.com/ensapra/handoff/main/schema/handoff.schema.json" }
```

## Status

Draft 0.1, open for feedback: issues and pull requests are welcome ([CONTRIBUTING.md](CONTRIBUTING.md)). Fields freeze at 1.0.

## License

[MIT](LICENSE): spec, schema, docs and templates. Copy the templates into any game, closed source included.
