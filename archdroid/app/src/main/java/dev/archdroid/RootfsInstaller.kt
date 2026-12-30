package dev.archdroid

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the official Arch Linux ARM aarch64 root filesystem and unpacks it
 * into the app's private files directory. No root is needed.
 *
 * Assumption to verify on a device: the Android system `tar` (toybox) can
 * extract a .tar.gz with symlinks. If it cannot, bundle a static tar binary
 * as another native library and call it here instead.
 */
class RootfsInstaller(private val context: Context) {

    companion object {
        const val ROOTFS_URL = "http://os.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz"
    }

    val rootfsDir: File get() = File(context.filesDir, "archlinux")
    private val marker: File get() = File(rootfsDir, ".installed")

    fun isInstalled(): Boolean = marker.exists()

    /** Blocking. Call from a background thread. [log] receives progress lines. */
    fun install(log: (String) -> Unit) {
        val archive = File(context.cacheDir, "archlinux-rootfs.tar.gz")

        log("Baixando rootfs do Arch Linux ARM...")
        download(URL(ROOTFS_URL), archive, log)

        log("Extraindo (pode demorar)...")
        rootfsDir.deleteRecursively()
        rootfsDir.mkdirs()
        val process = ProcessBuilder("tar", "-xzf", archive.absolutePath, "-C", rootfsDir.absolutePath)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        val code = process.waitFor()
        if (code != 0) error("tar falhou ($code): $output")

        archive.delete()
        marker.writeText("ok")
        log("Rootfs instalado em ${rootfsDir.absolutePath}")
    }

    private fun download(url: URL, target: File, log: (String) -> Unit) {
        // HttpURLConnection does not follow http -> https redirects, so follow them by hand.
        var current = url
        var conn: HttpURLConnection
        var hops = 0
        while (true) {
            conn = current.openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.instanceFollowRedirects = false
            conn.connect()
            val code = conn.responseCode
            if (code in 300..399 && hops < 5) {
                val location = conn.getHeaderField("Location") ?: error("redirecionamento sem Location de $current")
                current = URL(current, location)
                conn.disconnect()
                hops++
                continue
            }
            if (code !in 200..299) error("HTTP $code ao baixar $current")
            break
        }

        val total = conn.contentLengthLong
        var done = 0L
        var nextReport = 10L
        conn.inputStream.use { input ->
            target.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0 && done * 100 / total >= nextReport) {
                        log("  ${done * 100 / total}%")
                        nextReport += 10
                    }
                }
            }
        }
    }
}
