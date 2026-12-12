# Handoff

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
    "export": ["--export-saves", "{file}"],
    "import": ["--import-saves", "{file}"]
  }
}
```

## Why

- **Commands, not paths.** The launcher never touches your folders. It runs your `export` / `import` commands and gets a zip back, or hands you a zip, a BIOS or a game file. You decide where everything goes, so one file works on every platform.
- **No storage permissions on Android.** Your saves stay in your app's private storage. The player approves a launcher once with one tap.
- **Independent and decentralized.** Each game ships its own file. No central catalog, server, account or signing authority, and no launcher gets special treatment.
- **Ports and emulators.** Emulators add how to open a game file (`rom_args`) and which systems they play.
- **Open or closed source.** The file ships in the build, not the source code.
- **Small.** A handful of top-level fields, most optional. Extras such as `settings` export/import, `saves.info`, `ready` and standard launch `options` (fullscreen, windowed, language) are one line each. A port needs about fifteen lines and two command-line flags.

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
- [examples/](examples): sample `handoff.json` files, one folder each: a minimal port, a full port, an emulator, a multi-game release.
- [templates/](templates): **making a game?** Copy-paste code for Android (Kotlin), C/C++ and Godot 4.
- [testing/](testing): **building a launcher?** A fake build for Windows, Linux and macOS to test your import with.

Point your editor at the schema for autocomplete:

```json
{ "$schema": "https://raw.githubusercontent.com/ensapra/handoff-spec/main/schema/handoff.schema.json" }
```

## Status

Draft 0.1, open for feedback: issues and pull requests are welcome ([CONTRIBUTING.md](CONTRIBUTING.md)). Fields freeze at 1.0.

## License

[MIT](LICENSE): spec, schema, docs and templates. Copy the templates into any game, closed source included.
