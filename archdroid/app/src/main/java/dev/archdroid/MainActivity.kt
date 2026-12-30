package dev.archdroid

import android.app.Activity
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.OutputStreamWriter
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private var shellIn: OutputStreamWriter? = null

    private val installer by lazy { RootfsInstaller(this) }

    // One writer thread keeps commands in the order they were typed.
    private val writeExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        output = findViewById(R.id.output)
        scroll = findViewById(R.id.scroll)
        input = findViewById(R.id.input)
        val send: Button = findViewById(R.id.send)

        send.setOnClickListener { sendLine() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendLine(); true } else false
        }

        thread(name = "bootstrap") {
            try {
                if (!installer.isInstalled()) {
                    installer.install { line -> appendLine(line) }
                }
                startShell(installer.rootfsDir)
            } catch (e: Throwable) {
                appendLine("ERRO: ${e.message}")
            }
        }
    }

    private fun startShell(rootfs: File) {
        val process = ProotSession(this, rootfs).start()
        shellIn = OutputStreamWriter(process.outputStream)
        appendLine("Shell do Arch iniciada.")

        thread(name = "shell-reader") {
            process.inputStream.bufferedReader().forEachLine { appendLine(it) }
            appendLine("[shell encerrada]")
            shellIn = null
        }
    }

    private fun sendLine() {
        val text = input.text.toString()
        input.setText("")
        val writer = shellIn
        if (writer == null) {
            appendLine("Shell ainda não está pronta.")
            return
        }
        writeExecutor.execute {
            writer.write(text + "\n")
            writer.flush()
        }
    }

    private fun appendLine(line: String) {
        runOnUiThread {
            output.append(line + "\n")
            scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }
}
