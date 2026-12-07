package com.ultracode.app.linux

import android.content.Context
import android.os.Build
import com.ultracode.app.data.ErrorLogStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

sealed interface InstallEvent {
    data class Stage(val title: String, val detail: String = "") : InstallEvent
    data class Progress(val downloaded: Long, val total: Long) : InstallEvent
}

/** Downloads, verifies and extracts the official Ubuntu Base rootfs. */
class UbuntuInstaller(
    context: Context,
    private val rootfs: Rootfs = Rootfs(context),
    private val logs: ErrorLogStore = ErrorLogStore(context)
) {
    suspend fun install(onEvent: (InstallEvent) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" }) {
                "Ultra Code's Ubuntu runtime currently requires an ARM64 Android device."
            }
            rootfs.prepareDirectories()
            val archive = File(rootfs.downloads, ARCHIVE_NAME)
            onEvent(InstallEvent.Stage("Ubuntu is downloading", "Official Ubuntu Base 24.04 LTS • ARM64"))
            download(ROOTFS_URL, archive) { done, total -> onEvent(InstallEvent.Progress(done, total)) }

            onEvent(InstallEvent.Stage("Checking download", "SHA-256 verification"))
            val expected = fetchExpectedSha()
            val actual = sha256(archive)
            require(actual.equals(expected, ignoreCase = true)) {
                "Ubuntu archive checksum mismatch. Expected $expected, received $actual."
            }

            onEvent(InstallEvent.Stage("Extracting Ubuntu", "This can take several minutes"))
            rootfs.ubuntu.deleteRecursively()
            rootfs.ubuntu.mkdirs()
            extractWithToybox(archive)

            onEvent(InstallEvent.Stage("Configuring Linux", "DNS, packages and workspace"))
            configureRootfs()
            rootfs.markInstalled()
            archive.delete()
            onEvent(InstallEvent.Stage("Ubuntu is ready", "Open Terminal or install a coding agent"))
        }.onFailure { t ->
            logs.record("ubuntu/install", t.stackTraceToString())
            rootfs.wipe()
        }
    }

    private fun download(url: String, target: File, progress: (Long, Long) -> Unit) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Ultra-Code/1.0 Android")
        }
        connection.connect()
        require(connection.responseCode in 200..299) { "Download failed: HTTP ${connection.responseCode}" }
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(128 * 1024)
                var done = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    done += read
                    progress(done, total)
                }
            }
        }
    }

    private fun fetchExpectedSha(): String {
        val text = URL(SHA_URL).readText()
        val line = text.lineSequence().firstOrNull { it.trim().endsWith(ARCHIVE_NAME) }
            ?: error("Could not find $ARCHIVE_NAME in Ubuntu SHA256SUMS")
        return line.trim().substringBefore(' ')
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                md.update(buffer, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(Locale.US, it) }
    }

    private fun extractWithToybox(archive: File) {
        val commands = listOf(
            listOf("/system/bin/tar", "-xzf", archive.absolutePath, "-C", rootfs.ubuntu.absolutePath),
            listOf("/system/bin/toybox", "tar", "-xzf", archive.absolutePath, "-C", rootfs.ubuntu.absolutePath)
        )
        var finalError = ""
        for (command in commands) {
            val result = runCatching {
                val p = ProcessBuilder(command).redirectErrorStream(true).start()
                val output = p.inputStream.bufferedReader().readText()
                val code = p.waitFor()
                code to output
            }.getOrElse { -1 to (it.message ?: "extractor unavailable") }
            if (result.first == 0) return
            finalError = result.second
        }
        error("Android tar could not extract Ubuntu: $finalError")
    }

    private fun configureRootfs() {
        fun write(path: String, content: String) {
            val f = File(rootfs.ubuntu, path.removePrefix("/"))
            f.parentFile?.mkdirs(); f.writeText(content)
        }
        write("/etc/resolv.conf", "nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        write("/etc/hostname", "ultra-code\n")
        write("/etc/hosts", "127.0.0.1 localhost\n127.0.1.1 ultra-code\n::1 localhost\n")
        File(rootfs.ubuntu, "root/projects").mkdirs()
        write("/root/.bashrc", BASH_RC)
        write("/etc/apt/apt.conf.d/99ultracode", "APT::Sandbox::User \"root\";\nAcquire::Check-Valid-Until \"false\";\n")
    }

    companion object {
        private const val VERSION = "24.04.5"
        private const val ARCHIVE_NAME = "ubuntu-base-$VERSION-base-arm64.tar.gz"
        private const val BASE = "https://cdimage.ubuntu.com/ubuntu-base/releases/$VERSION/release"
        private const val ROOTFS_URL = "$BASE/$ARCHIVE_NAME"
        private const val SHA_URL = "$BASE/SHA256SUMS"
        private const val BASH_RC = """export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/root/.local/bin:/root/.bun/bin
export HOME=/root
export TERM=xterm-256color
export LANG=C.UTF-8
alias ll='ls -alF --color=auto'
PS1='\[\e[38;5;141m\]ultra\[\e[0m\]:\[\e[38;5;121m\]\w\[\e[0m\]$ '
cd /root/projects 2>/dev/null || true
"""
    }
}
