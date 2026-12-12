# Testing

A minimal build folder for testing a launcher's `handoff.json` import on Windows, Linux and macOS.

- `handoff.json`: launch info only (program per platform, args, two options).
- `bin/handoff-test-port`: a tiny program for Linux and macOS that prints its arguments and working directory, then exits. Nothing to compile.
- `src/handoff-test-port.c`: the same program in C, for Windows. Build it into `bin/handoff-test-port.exe` with any C compiler, e.g. `gcc -O2 -o bin/handoff-test-port.exe src/handoff-test-port.c`.

## What to check

A launcher importing this folder should:

1. Show `bin/handoff-test-port` (`.exe` on Windows) with the arguments `--data assets`.
2. Resolve the program inside this folder and run it without a shell.
3. Pass the chosen option (`--fullscreen` or `--windowed`) after the arguments.

The program prints exactly what it received, so you can check all of that by eye.

To test the path checks, change a `program` entry to `../outside` or an absolute path such as `/usr/bin/true` or `C:\Windows\notepad.exe`: the schema rejects them, and a launcher should refuse them.

Android: a test APK is planned.
