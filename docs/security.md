# Security

Goal: any launcher the player chooses can play the game and sync its saves, and no other app can read or overwrite them. No central authority decides who is trusted. The player and the developer do.

## Android commands

Any app can start another app's exported activity, so the game checks every command:

1. **Who is asking.** Commands only come through `startActivityForResult`, so Android gives the game the caller's package (`getCallingActivity()`). The caller can't fake it.
2. **Which key signed it.** The game reads the caller's signing certificate (SHA-256). Another app reusing the package name has a different certificate.
3. **The player decides, once.** For a new launcher the game shows: *Let **Launcher** back up and restore this game's saves and add files it needs? Allow / Don't allow.* It remembers package + certificate. The player can withdraw it from the game's settings (`HandoffTrust.forget`).
4. **Optional pre-trust.** A developer may list launcher certificates that skip the prompt. That only adds launchers, never blocks one.
5. **One file per command.** The launcher shares one `content://` link for one intent. The game never sees the launcher's other files; the launcher never sees the game's folders.
6. **Every command needs trust**, export too: saves can hold names and personal data.

What a launcher can't do through Handoff: read private folders, run code in the game, or use commands while the game runs.

## Files

- With `sha256`, the launcher refuses any other file. Without it, the game checks the file and answers `4` when it's wrong.
- Save archives are checked by both sides: relative paths only, no `..`, no links, at most 4000 files and 1 GiB.
- Imports are atomic: on any failure the old files stay.

## `handoff.json` itself

A launcher treats the file as untrusted input: it ships with the game, so it can only describe that game. Launchers SHOULD:

- run only `launch.program` from inside the build (no absolute paths, no `..`), never a shell;
- keep save `paths` inside the placeholders' folders, and refuse paths that climb out with `..`;
- ignore unknown fields.

## Desktop

No prompt: programs running as the same user can already read these folders, so Handoff adds nothing an attacker couldn't do anyway.

## Reporting a problem

Open an issue, or for something sensitive, contact the maintainers privately through GitHub.
