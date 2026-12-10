# Android

Android keeps each app's private folders closed to every other app. Handoff works with that instead of around it: when a launcher can't reach a file, it asks the game to do the work in its own sandbox.

## Starting

Nothing to add for most games:

- **Ports:** the launcher opens your normal launcher activity, with the filled-in arguments in the `args` string-array extra and `HANDOFF` = `true`.
- **Emulators:** the launcher sends `ACTION_VIEW` with the game file as a `content://` link. If your emulator already opens files from file managers, it already works.

## Commands

Commands (`saves.*`, `settings.*`, `files[].import`, `ready`) need one activity in the game. Copy [`templates/android/HandoffActivity.kt`](../templates/android/HandoffActivity.kt), fill in your functions, and add:

```xml
<activity
    android:name=".HandoffActivity"
    android:exported="true"
    android:excludeFromRecents="true"
    android:noHistory="true"
    android:configChanges="orientation|screenSize|screenLayout|keyboard|keyboardHidden|navigation|uiMode"
    android:theme="@android:style/Theme.Translucent.NoTitleBar">
    <intent-filter>
        <action android:name="handoff.action.COMMAND" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>
</activity>
```

No permission is needed. The activity runs in your app's process, so native games can call their C/C++ code through JNI.

### What the launcher sends

| Part | Value |
| --- | --- |
| action | `handoff.action.COMMAND` |
| package | the game's package (explicit) |
| `args` extra | the command's arguments, `{file}` and `{rom}` as `-` |
| data | for commands with `{file}`: a `content://` link to the file, from the launcher's `FileProvider` |
| flags | `FLAG_GRANT_READ_URI_PERMISSION` (import) or `FLAG_GRANT_WRITE_URI_PERMISSION` (export) |
| `rom` extra | for `per_game` emulator commands: a `content://` link to the game file, also granted for reading |

The launcher MUST use `startActivityForResult`. That's what lets Android tell the game who is asking, and the game refuses anything else.

```kotlin
val file = File(cacheDir, "saves.zip")
val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
val intent = Intent("handoff.action.COMMAND")
    .setPackage(gamePackage)
    .setDataAndType(uri, "application/zip")
    .putExtra("args", arrayOf("--export-saves", "-"))
    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
startForResult.launch(intent) // RESULT_OK, RESULT_CANCELED or RESULT_FIRST_USER + n
```

Android drops the grant when the activity finishes.

What comes back in the result `Intent`: `error` (string) on failure, `info` (JSON string) for `saves.info`, `missing` (string array) when `ready` answers `RESULT_FIRST_USER + 5`.

## Reading `handoff.json`

```kotlin
val json = packageManager.getResourcesForApplication(pkg).assets.open("handoff.json").bufferedReader().readText()
```

Finding apps that answer commands:

```kotlin
packageManager.queryIntentActivities(Intent("handoff.action.COMMAND"), 0)
```

Launchers on Android 11+ declare what they look for:

```xml
<queries>
    <intent><action android:name="handoff.action.COMMAND" /></intent>
    <intent><action android:name="android.intent.action.MAIN" /></intent>
</queries>
```

## Notes

- Commands are never sent while the game runs.
- Keep the command activity light: don't boot the engine to zip a folder.
