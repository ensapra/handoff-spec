/* Test program for launchers (Windows build of bin/handoff-test-port).
 * Prints how it was started and exits. Build: cc -O2 -o handoff-test-port.exe handoff-test-port.c */
#include <stdio.h>
#ifdef _WIN32
#include <direct.h>
#define getcwd _getcwd
#else
#include <unistd.h>
#endif

int main(int argc, char **argv) {
    char cwd[4096];
    printf("handoff-test-port started with %d argument(s):\n", argc - 1);
    for (int i = 1; i < argc; i++) printf("  [%s]\n", argv[i]);
    printf("working directory: %s\n", getcwd(cwd, sizeof cwd) ? cwd : "?");
    return 0;
}
