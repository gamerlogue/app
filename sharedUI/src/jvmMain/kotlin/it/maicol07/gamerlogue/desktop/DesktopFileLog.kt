package it.maicol07.gamerlogue.desktop

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import it.maicol07.gamerlogue.services.appDataDirectory
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.logging.FileHandler
import java.util.logging.Formatter
import java.util.logging.Level
import java.util.logging.LogRecord

private const val MAX_LOG_BYTES = 1_000_000
private const val MAX_LOG_FILES = 2

/** URL queries and fragments can carry OAuth codes and tokens. */
private val urlParameters = Regex("""(https?://[^\s?#"']*)[?#][^\s"']*""")

/** kotlinx.serialization quotes the payload it could not read, up to the stack trace. */
private val jsonInput = Regex("""JSON input: .*?(?=\n\s+at |\nCaused by: |\z)""", RegexOption.DOT_MATCHES_ALL)

/** Keeps warnings and errors in `logs/` of the data directory: the installed app has no console to print them to. */
internal fun installFileLog() {
    try {
        Logger.addLogWriter(FileLogWriter((appDataDirectory() / "logs").toNioPath()))
    } catch (e: IOException) {
        // The app works without its log file.
        Logger.w(e) { "Log file not available" }
    }
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        Logger.e(error) { "Uncaught exception in ${thread.name}" }
        previous?.uncaughtException(thread, error)
    }
}

internal class FileLogWriter(directory: Path) : LogWriter(), AutoCloseable {
    private val handler: FileHandler

    init {
        Files.createDirectories(directory)
        // FileHandler expands % sequences in the whole path, not just in the file name.
        val pattern = directory.toString().replace("%", "%%") + "/gamerlogue-%g.log"
        handler = FileHandler(pattern, MAX_LOG_BYTES, MAX_LOG_FILES, true).apply {
            encoding = Charsets.UTF_8.name()
            formatter = PlainFormatter
        }
    }

    override fun isLoggable(tag: String, severity: Severity): Boolean = severity >= Severity.Warn

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val text = listOfNotNull("$severity [$tag] $message", throwable?.stackTraceToString()).joinToString("\n")
        handler.publish(LogRecord(Level.SEVERE, redact(text)))
    }

    override fun close() = handler.close()
}

private fun redact(text: String): String = text
    .replace(urlParameters, "$1?<redacted>")
    .replace(jsonInput, "JSON input: <redacted>")

private object PlainFormatter : Formatter() {
    override fun format(record: LogRecord): String = "${record.instant} ${record.message.trimEnd()}\n"
}
