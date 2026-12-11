/*
 * Handoff for Android, template version 0.1 (MIT licence).
 * https://github.com/ensapra/handoff-spec
 *
 * Lets a launcher the player approved run this game's commands (export saves, import saves,
 * import a file) without any access to the game's folders. Copy this file into your app, change
 * the package line, fill in the three functions marked YOUR CODE, and add the <activity> from
 * docs/android.md to your manifest. In your main activity, call HandoffSession.started(this) in
 * onCreate and HandoffSession.stopped(this) in onDestroy, so commands are refused while the game runs.
 *
 * Security, in short (docs/security.md):
 *  - Only callers that use startActivityForResult are answered: Android then tells us who they are.
 *  - The caller's signing certificate is checked; the player approves each launcher once.
 *  - The file arrives as a one-time content:// link, valid only while this activity runs.
 */
package com.example.mygame

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors

class HandoffActivity : Activity() {

    // ---------- YOUR CODE ----------

    /** Write every save into [out] as a zip: any layout you like (HandoffZip uses 0/, 1/, ... one folder per save folder).
     *  Return SpecResult.NOTHING when there are no saves yet. Emulators with "per_game": [rom]
     *  is the game whose saves to export (read it with contentResolver), otherwise null. */
    private fun exportSaves(args: List<String>, out: OutputStream, rom: Uri?): Int {
        // Example: HandoffZip.write(out, listOf(File(filesDir, "saves")))
        return SpecResult.UNSUPPORTED
    }

    /** Replace the saves with the zip in [input]. Unpack to a temporary folder first and
     *  swap it in only when everything was read, so a broken file never costs a save. */
    private fun importSaves(args: List<String>, input: InputStream, rom: Uri?): Int {
        // Example: HandoffZip.read(input, listOf(File(filesDir, "saves")))
        return SpecResult.UNSUPPORTED
    }

    /** Take a file the launcher already checked (BIOS, keys, game file) and put it where the
     *  game needs it. [args] tells you which one, e.g. ["--import-bios", "-"]. */
    private fun importFile(args: List<String>, input: InputStream): Int {
        return SpecResult.UNSUPPORTED
    }

    /** Optional: write the player's settings into [out] (a zip; leave out machine-specific values),
     *  and restore them from [input]. Return SpecResult.UNSUPPORTED if you don't offer this. */
    private fun exportSettings(args: List<String>, out: OutputStream): Int = SpecResult.UNSUPPORTED
    private fun importSettings(args: List<String>, input: InputStream): Int = SpecResult.UNSUPPORTED

    /** Describe the current saves without exporting them: return a JSON string such as
     *  {"modified": "2026-12-10T21:30:00Z", "size": 48213, "files": 3} ("modified": null when none). */
    private fun savesInfo(args: List<String>, rom: Uri?): String {
        return """{"modified": null, "size": 0, "files": 0}"""
    }

    /** Ids (from "files" in handoff.json) of anything still missing; empty when ready to play. */
    private fun missingFiles(args: List<String>): List<String> {
        return emptyList()
    }

    /** Launchers trusted without asking, by signing certificate SHA-256 (lowercase hex).
     *  Optional: leave empty to ask the player about every launcher. */
    private val preTrusted = setOf<String>(
        // "<64 hex characters>", // a launcher you work with
    )

    /** Which of your arguments start which command. Match these to handoff.json. */
    private fun commandOf(args: List<String>): Command? = when (args.firstOrNull()) {
        "--export-saves" -> Command.EXPORT_SAVES
        "--import-saves" -> Command.IMPORT_SAVES
        "--import-bios", "--import-file" -> Command.IMPORT_FILE
        "--export-settings" -> Command.EXPORT_SETTINGS
        "--import-settings" -> Command.IMPORT_SETTINGS
        "--saves-info" -> Command.SAVES_INFO
        "--ready" -> Command.READY
        else -> null
    }

    // ---------- the rest normally stays as it is ----------

    enum class Command(val needsFile: Boolean) {
        EXPORT_SAVES(true), IMPORT_SAVES(true), IMPORT_FILE(true),
        EXPORT_SETTINGS(true), IMPORT_SETTINGS(true), SAVES_INFO(false), READY(false)
    }

    object SpecResult {
        const val OK = Activity.RESULT_OK
        const val DENIED = Activity.RESULT_CANCELED
        const val NOTHING = Activity.RESULT_FIRST_USER + 2
        const val UNSUPPORTED = Activity.RESULT_FIRST_USER + 3
        const val INVALID = Activity.RESULT_FIRST_USER + 4
        const val MISSING = Activity.RESULT_FIRST_USER + 5
        const val BUSY = Activity.RESULT_FIRST_USER + 6
        const val FAILED = Activity.RESULT_FIRST_USER + 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // the prompt survived a rotation; keep waiting

        val caller = callingActivity?.packageName
        val args = intent.getStringArrayExtra("args")?.toList().orEmpty()
        val command = commandOf(args)
        val uri = intent.data
        if (caller == null || caller == packageName) return finishWith(SpecResult.DENIED, "Use startActivityForResult.")
        if (command == null) return finishWith(SpecResult.UNSUPPORTED, "Unknown command.")
        if (command.needsFile && (uri == null || uri.scheme != "content")) return finishWith(SpecResult.INVALID, "No file.")
        if (HandoffSession.gameRunning) return finishWith(SpecResult.BUSY, "The game is running.")

        val cert = HandoffTrust.certificateOf(this, caller)
            ?: return finishWith(SpecResult.DENIED, "Caller has no single signing certificate.")
        if (cert in preTrusted || HandoffTrust.isTrusted(this, caller, cert)) {
            run(command, args, uri)
        } else {
            ask(caller, cert, command, args, uri)
        }
    }

    private fun ask(caller: String, cert: String, command: Command, args: List<String>, uri: Uri?) {
        val name = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(caller, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            caller
        }
        val game = applicationInfo.loadLabel(packageManager)
        AlertDialog.Builder(this)
            .setTitle("Allow $name?")
            .setMessage("Let $name back up and restore $game's saves and add files it needs?")
            .setPositiveButton("Allow") { _, _ ->
                HandoffTrust.trust(this, caller, cert)
                run(command, args, uri)
            }
            .setNegativeButton("Don't allow") { _, _ -> finishWith(SpecResult.DENIED, "Not allowed.") }
            .setOnCancelListener { finishWith(SpecResult.DENIED, "Not allowed.") }
            .show()
    }

    private fun run(command: Command, args: List<String>, uri: Uri?) {
        // Off the main thread: a zip of saves can take a moment. Android keeps the link valid
        // until this activity finishes.
        val rom = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra("rom", Uri::class.java)
                  else @Suppress("DEPRECATION") intent.getParcelableExtra<Uri>("rom")
        if (!HandoffSession.commandRunning.compareAndSet(false, true)) return finishWith(SpecResult.BUSY, "Another command is running.")
        Executors.newSingleThreadExecutor().execute {
            val extras = Intent()
            val code = try {
                if (HandoffSession.gameRunning) SpecResult.BUSY else
                when (command) {
                    Command.EXPORT_SAVES -> contentResolver.openOutputStream(uri!!, "wt")!!.use { exportSaves(args, it, rom) }
                    Command.IMPORT_SAVES -> contentResolver.openInputStream(uri!!)!!.use { importSaves(args, it, rom) }
                    Command.IMPORT_FILE -> contentResolver.openInputStream(uri!!)!!.use { importFile(args, it) }
                    Command.EXPORT_SETTINGS -> contentResolver.openOutputStream(uri!!, "wt")!!.use { exportSettings(args, it) }
                    Command.IMPORT_SETTINGS -> contentResolver.openInputStream(uri!!)!!.use { importSettings(args, it) }
                    Command.SAVES_INFO -> { extras.putExtra("info", savesInfo(args, rom)); SpecResult.OK }
                    Command.READY -> {
                        val missing = missingFiles(args)
                        if (missing.isEmpty()) SpecResult.OK
                        else { extras.putExtra("missing", missing.toTypedArray()); SpecResult.MISSING }
                    }
                }
            } catch (e: SecurityException) {
                SpecResult.DENIED
            } catch (e: Exception) {
                SpecResult.FAILED
            }
            HandoffSession.commandRunning.set(false)
            runOnUiThread { setResult(code, extras); finish() }
        }
    }

    private fun finishWith(code: Int, error: String?) {
        setResult(code, if (error == null) null else Intent().putExtra("error", error))
        finish()
    }
}

/**
 * Tracks whether the game itself is open, so commands are refused while it runs (busy), and sends
 * the launcher's optional "handoff_closed" notice when the player closes the game.
 *
 *     override fun onCreate(b: Bundle?) { super.onCreate(b); HandoffSession.started(this) }
 *     override fun onDestroy() { HandoffSession.stopped(this); super.onDestroy() }
 *
 * Set "close_notice": true in handoff.json's "launch" once you call these.
 */
object HandoffSession {
    @Volatile var gameRunning = false
        private set
    val commandRunning = java.util.concurrent.atomic.AtomicBoolean(false)
    private var closedNotice: PendingIntent? = null

    fun started(activity: Activity) {
        gameRunning = true
        val notice = if (Build.VERSION.SDK_INT >= 33)
            activity.intent.getParcelableExtra("handoff_closed", PendingIntent::class.java)
        else @Suppress("DEPRECATION") activity.intent.getParcelableExtra<PendingIntent>("handoff_closed")
        if (notice != null) closedNotice = notice
    }

    fun stopped(activity: Activity) {
        if (!activity.isFinishing) return // only rotating or going to the background
        gameRunning = false
        val notice = closedNotice ?: return
        closedNotice = null
        try { notice.send() } catch (e: PendingIntent.CanceledException) { /* launcher is gone */ }
    }
}

/** The launchers the player allowed, each remembered with its signing certificate. */
object HandoffTrust {
    private const val PREFS = "handoff_trust"

    fun isTrusted(c: Context, pkg: String, cert: String): Boolean =
        prefs(c).getString(pkg, null) == cert

    fun trust(c: Context, pkg: String, cert: String) {
        prefs(c).edit().putString(pkg, cert).apply()
    }

    /** Call from your settings screen to withdraw a launcher's access. */
    fun forget(c: Context, pkg: String) {
        prefs(c).edit().remove(pkg).apply()
    }

    fun trusted(c: Context): Set<String> = prefs(c).all.keys

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** SHA-256 of the package's signing certificate, or null when it has none or several
     *  (multiple signers aren't supported, to keep the check simple and strict). */
    fun certificateOf(c: Context, pkg: String): String? = try {
        val pm = c.packageManager
        val certs = if (Build.VERSION.SDK_INT >= 28) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo ?: return null
            if (info.hasMultipleSigners()) return null
            // The current certificate after any key rotation.
            info.signingCertificateHistory?.lastOrNull()?.let { arrayOf(it) }
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
        }
        if (certs == null || certs.size != 1) null
        else MessageDigest.getInstance("SHA-256").digest(certs[0].toByteArray())
            .joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        null
    }
}
