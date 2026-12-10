# Android template

Two files to copy into your app (change the `package` line in both):

- [`HandoffActivity.kt`](HandoffActivity.kt): answers launchers, checks who is asking, shows the one-tap Allow, runs your code. Fill in the three functions marked `YOUR CODE`.
- [`HandoffZip.kt`](HandoffZip.kt): optional helper that writes and reads the save archive for plain save folders.

Then:

1. Add the `<activity>` from [docs/android.md](../../docs/android.md) to your manifest.
2. Put your `handoff.json` (the same file as your desktop builds) in `app/src/main/assets/`.
3. Optional: in your settings screen, list `HandoffTrust.trusted(context)` and let players remove a launcher with `HandoffTrust.forget(context, pkg)`.

## SDL and native games

The activity runs in your game's process, so the three functions can call your C/C++ code through JNI. Pass a file descriptor instead of a path:

```kotlin
contentResolver.openFileDescriptor(uri, "wt")!!.use { pfd -> nativeExportSaves(pfd.detachFd()) }
```

In C, `fdopen(fd, "wb")` gives you a normal `FILE*`.

## Testing

`adb shell am start` can't test this, because it doesn't start the activity for a result, so the game refuses it on purpose. Test with a launcher that supports Handoff, or with a few lines in a debug app:

```kotlin
val file = File(cacheDir, "saves.zip").apply { createNewFile() }
val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
startActivityForResult(
    Intent("handoff.action.COMMAND").setPackage("com.example.mygame")
        .setDataAndType(uri, "application/zip")
        .putExtra("args", arrayOf("--export-saves", "-"))
        .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION),
    1,
)
```

The test app needs a `<queries>` entry for the action (see docs/android.md) and its own `FileProvider`.
