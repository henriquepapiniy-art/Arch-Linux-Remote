package dev.archdroid

import android.content.Context
import java.io.File

/**
 * Starts a shell inside the Arch rootfs using proot (ptrace based, no root).
 *
 * proot is shipped as the native library `libproot.so` (arm64-v8a), so Android
 * extracts it into nativeLibraryDir and lets us execute it.
 *
 * Note: this runs without a pseudo-terminal, so there is no job control and
 * full-screen programs (vim, htop) will not behave. It is a first step.
 */
class ProotSession(private val context: Context, private val rootfs: File) {

    fun start(): Process {
        val proot = File(context.applicationInfo.nativeLibraryDir, "libproot.so")
        require(proot.canExecute()) { "libproot.so ausente ou sem permissão de execução: ${proot.path}" }

        val tmp = File(context.cacheDir, "proot-tmp").apply { mkdirs() }

        val command = listOf(
            proot.absolutePath,
            "--kill-on-exit",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-w", "/root",
            "/usr/bin/env", "-i",
            "HOME=/root",
            "TERM=xterm-256color",
            "LANG=C.UTF-8",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/bin:/usr/sbin:/sbin:/bin",
            "/bin/bash", "--login"
        )

        val builder = ProcessBuilder(command).redirectErrorStream(true)
        builder.environment()["PROOT_TMP_DIR"] = tmp.absolutePath
        // Some Android kernels or builds reject seccomp use by proot; if that
        // happens, uncomment the next line and report what was observed.
        // builder.environment()["PROOT_NO_SECCOMP"] = "1"
        return builder.start()
    }
}
