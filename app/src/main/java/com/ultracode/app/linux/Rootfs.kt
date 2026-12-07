package com.ultracode.app.linux

import android.content.Context
import java.io.File

/**
 * Layout of the private Linux environment.
 *
 *   filesDir/linux/
 *     ubuntu/      <- the Ubuntu root filesystem
 *     tmp/         <- TMPDIR handed to proot and the guest
 *     lib/         <- renamed copies of the bundled native libs proot needs
 *     downloads/   <- rootfs archive while it is being fetched
 */
class Rootfs(context: Context) {
    val base: File = File(context.filesDir, "linux")
    val ubuntu: File = File(base, "ubuntu")
    val tmp: File = File(base, "tmp")
    val lib: File = File(base, "lib")
    val downloads: File = File(base, "downloads")
    private val marker: File = File(base, "installed.ok")

    fun prepareDirectories() {
        listOf(base, ubuntu, tmp, lib, downloads).forEach { it.mkdirs() }
    }

    val isInstalled: Boolean
        get() = marker.exists() && File(ubuntu, "bin/sh").let { it.exists() || it.isSymlinkLike }

    fun markInstalled() {
        prepareDirectories()
        marker.writeText("ok")
    }

    fun wipe() {
        marker.delete()
        ubuntu.deleteRecursively()
        tmp.deleteRecursively()
        downloads.deleteRecursively()
        prepareDirectories()
    }

    fun installedSizeBytes(): Long = ubuntu.walkTopDown()
        .filter { it.isFile }
        .sumOf { runCatching { it.length() }.getOrDefault(0L) }

    private val File.isSymlinkLike: Boolean
        get() = runCatching { canonicalFile != absoluteFile }.getOrDefault(false)
}
