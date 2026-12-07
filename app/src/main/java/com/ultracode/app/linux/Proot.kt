package com.ultracode.app.linux

import android.content.Context
import java.io.File

/**
 * Builds the proot command line that enters the Ubuntu rootfs.
 *
 * Android 10+ refuses to exec() files from the app data directory, so the proot
 * binaries ship inside the APK as jniLibs and are executed from nativeLibraryDir,
 * which stays executable. jniLibs may only contain lib*.so names, so the two
 * shared objects proot dlopen()s by their real name are copied once into lib/.
 */
class Proot(context: Context, private val rootfs: Rootfs) {

    private val nativeDir = File(context.applicationInfo.nativeLibraryDir)

    val executable: File get() = File(nativeDir, "libproot.so")
    private val loader: File get() = File(nativeDir, "libprootloader.so")
    private val loader32: File get() = File(nativeDir, "libprootloader32.so")

    val isAvailable: Boolean get() = executable.exists() && executable.canExecute()

    fun unavailableReason(): String = when {
        !executable.exists() ->
            "libproot.so is missing from this build. The APK must be built with the proot " +
                "binaries in app/src/main/jniLibs/arm64-v8a/ (see tools/fetch-proot.sh)."
        !executable.canExecute() ->
            "libproot.so exists but is not executable. Reinstall the app; do not move it to external storage."
        else -> ""
    }

    fun prepare() {
        rootfs.prepareDirectories()
        copyIfDifferent(File(nativeDir, "libtalloc.so"), File(rootfs.lib, "libtalloc.so.2"))
        copyIfDifferent(File(nativeDir, "libandroidshmem.so"), File(rootfs.lib, "libandroid-shmem.so"))
    }

    /** Full argv, argv[0] included, for running a command inside the guest with bash. */
    fun argv(guestCommand: String, workDir: String = "/root"): List<String> = buildList {
        add(executable.absolutePath)
        add("--kill-on-exit")
        add("--link2symlink")
        add("--sysvipc")
        add("-H")
        add("-0")
        add("-r"); add(rootfs.ubuntu.absolutePath)
        add("-b"); add("/dev")
        add("-b"); add("/proc")
        add("-b"); add("/sys")
        add("-b"); add("${rootfs.ubuntu.absolutePath}/root:/dev/shm")
        add("-b"); add("/dev/urandom:/dev/random")
        add("-b"); add("/proc/self/fd:/dev/fd")
        add("-b"); add("/proc/self/fd/0:/dev/stdin")
        add("-b"); add("/proc/self/fd/1:/dev/stdout")
        add("-b"); add("/proc/self/fd/2:/dev/stderr")
        add("-w"); add(workDir)
        add("/usr/bin/env")
        add("-i")
        add("HOME=/root")
        add("PATH=$GUEST_PATH")
        add("TERM=xterm-256color")
        add("LANG=C.UTF-8")
        add("TMPDIR=/tmp")
        add("DEBIAN_FRONTEND=noninteractive")
        add("ULTRA_CODE=1")
        add("/bin/bash")
        add("--login")
        add("-c")
        add(guestCommand)
    }

    /** Host-side environment for the proot process itself. */
    fun applyHostEnv(builder: ProcessBuilder) {
        val env = builder.environment()
        env["PROOT_TMP_DIR"] = rootfs.tmp.absolutePath
        env["PROOT_LOADER"] = loader.absolutePath
        if (loader32.exists()) env["PROOT_LOADER_32"] = loader32.absolutePath
        env["LD_LIBRARY_PATH"] = "${rootfs.lib.absolutePath}:${nativeDir.absolutePath}"
        env["TMPDIR"] = rootfs.tmp.absolutePath
        env["HOME"] = rootfs.base.absolutePath
        env["TERM"] = "xterm-256color"
    }

    private fun copyIfDifferent(from: File, to: File) {
        if (!from.exists()) return
        if (to.exists() && to.length() == from.length()) return
        from.inputStream().use { input -> to.outputStream().use { input.copyTo(it) } }
        to.setReadable(true, false)
    }

    companion object {
        const val GUEST_PATH = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/root/.local/bin:/root/.bun/bin"
    }
}
