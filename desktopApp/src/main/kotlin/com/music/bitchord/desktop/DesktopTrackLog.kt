package com.music.bitchord.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.LinkedBlockingQueue

/** The few lines a resolve has to say about itself. */
internal object DesktopTrackLog {

    private val clock = DateTimeFormatter.ofPattern("HH:mm:ss")

    /** Lines wait here so a log from the UI thread never touches the disk. */
    private val queue = LinkedBlockingQueue<String>(8192)

    private val writer: Thread by lazy {
        Thread({
            while (true) {
                val line = try {
                    queue.take()
                } catch (_: InterruptedException) {
                    break
                }
                write(line)
            }
        }, "bitchord-log").apply {
            isDaemon = true
            start()
        }
    }

    /** `$XDG_STATE_HOME/bitchord/desktop.log`, or the usual default under $HOME. */
    private val file: Path? by lazy {
        runCatching {
            val state = System.getenv("XDG_STATE_HOME")?.takeIf { it.isNotBlank() }
                ?: "${System.getProperty("user.home")}/.local/state"
            val directory = Path.of(state, "bitchord")
            Files.createDirectories(directory)
            directory.resolve("desktop.log")
        }.getOrNull()
    }

    fun log(line: String) {
        val stamped = "${LocalTime.now().format(clock)}  $line"
        writer
        queue.offer("BitChord: $stamped")
    }

    private fun write(stamped: String) {
        println(stamped)
        val target = file ?: return
        runCatching {
            Files.writeString(
                target,
                stamped.removePrefix("BitChord: ") + System.lineSeparator(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND,
            )
        }
    }
}
