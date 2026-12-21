package it.maicol07.gamerlogue.desktop

import co.touchlab.kermit.Severity
import io.kotest.core.spec.style.StringSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

class FileLogWriterTest : StringSpec({
    "a failure is written with its stack trace but without URL parameters or JSON payloads" {
        val directory = tempdir()
        FileLogWriter(directory.toPath()).use { writer ->
            val cause = IllegalStateException("Unexpected token\nJSON input: {access_token:\nsecret-token}")
            val error = IllegalArgumentException("GET https://example.org/callback?code=secret-code failed", cause)
            writer.log(Severity.Error, "Request failed", "Test", error)
        }

        val log = directory.resolve("gamerlogue-0.log").readText()
        log shouldContain "Error [Test] Request failed"
        log shouldContain "https://example.org/callback?<redacted> failed"
        log shouldContain "Caused by: java.lang.IllegalStateException"
        log shouldContain "at it.maicol07.gamerlogue.desktop.FileLogWriterTest"
        log shouldNotContain "secret"
    }
})
