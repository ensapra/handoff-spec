/*
 * Game Handoff for Windows, Linux and macOS, template version 0.1 (MIT licence).
 * https://github.com/ensapra/handoff
 *
 * Call handoff_handle() first thing in main(). When the launcher started the game for a command, it
 * runs that command and returns 1 with the exit code; the game then exits without opening a
 * window. Otherwise it returns 0 and the game starts normally.
 *
 *     int main(int argc, char **argv) {
 *         int code;
 *         if (handoff_handle(argc, argv, &code)) return code;
 *         ...
 *     }
 *
 * Write the three handoff_* functions at the bottom (or anywhere in your code). Zip writing uses
 * whatever your game already has (miniz, libzip, zlib + minizip, PhysicsFS).
 */
#include <string.h>

enum {
    HANDOFF_OK = 0,
    HANDOFF_NOTHING = 2,     /* no saves yet: not an error */
    HANDOFF_UNSUPPORTED = 3, /* unknown command */
    HANDOFF_INVALID = 4,     /* the file is not valid */
    HANDOFF_FAILED = 1
};

/* YOUR CODE: write all saves into the zip at `path` (0/, 1/, ... one folder per saves.paths entry).
 * `game` is the --game value (multi-game releases) or the --rom path (emulators), else NULL. */
int handoff_export_saves(const char *path, const char *game);
/* YOUR CODE: replace the saves with the zip at `path`. Unpack to a temporary folder first and
 * swap it in only when everything was read. */
int handoff_import_saves(const char *path, const char *game);
/* YOUR CODE: take a file the launcher already checked (`what` is e.g. "bios") and put it where
 * the game needs it. */
int handoff_import_file(const char *what, const char *path);

/* Value after `flag`, or NULL. */
static const char *handoff_arg(int argc, char **argv, const char *flag) {
    for (int i = 1; i + 1 < argc; i++)
        if (strcmp(argv[i], flag) == 0) return argv[i + 1];
    return NULL;
}

int handoff_handle(int argc, char **argv, int *code) {
    const char *file;
    const char *game = handoff_arg(argc, argv, "--game");
    if (!game) game = handoff_arg(argc, argv, "--rom");

    if ((file = handoff_arg(argc, argv, "--export-saves"))) {
        *code = handoff_export_saves(file, game);
        return 1;
    }
    if ((file = handoff_arg(argc, argv, "--import-saves"))) {
        *code = handoff_import_saves(file, game);
        return 1;
    }
    if ((file = handoff_arg(argc, argv, "--import-bios"))) {
        *code = handoff_import_file("bios", file);
        return 1;
    }
    if ((file = handoff_arg(argc, argv, "--import-file"))) {
        *code = handoff_import_file("file", file);
        return 1;
    }
    return 0;
}

/*
 * Example (remove when you write your own): a game that already uses miniz.
 *
 * #include "miniz.h"
 * int handoff_export_saves(const char *path, const char *game) {
 *     mz_zip_archive zip = {0};
 *     if (!mz_zip_writer_init_file(&zip, path, 0)) return HANDOFF_FAILED;
 *     int files = 0;
 *     // for each save file under your save folder:
 *     //     mz_zip_writer_add_file(&zip, "0/slot1.sav", full_path, NULL, 0, MZ_DEFAULT_COMPRESSION);
 *     //     files++;
 *     mz_zip_writer_finalize_archive(&zip);
 *     mz_zip_writer_end(&zip);
 *     return files ? HANDOFF_OK : HANDOFF_NOTHING;
 * }
 */
