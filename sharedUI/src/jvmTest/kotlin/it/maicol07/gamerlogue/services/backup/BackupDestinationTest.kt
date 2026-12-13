package it.maicol07.gamerlogue.services.backup

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class BackupDestinationTest : StringSpec({
    "the newest backups are kept and the older ones named for deletion" {
        val names = listOf(
            "gamerlogue-backup-auto-2026-12-01T08-00-00.json",
            "gamerlogue-backup-auto-2026-12-03T08-00-00.json",
            "gamerlogue-backup-auto-2026-12-02T08-00-00.json",
        )

        obsoleteBackups(names, keep = 2) shouldBe listOf("gamerlogue-backup-auto-2026-12-01T08-00-00.json")
    }

    "an export the user saved by hand is never deleted, however many there are" {
        val names = listOf(
            "gamerlogue-backup-2026-12-01.json",
            "gamerlogue-backup-2026-12-02.json",
            "gamerlogue-backup-2026-12-03.json",
        )

        obsoleteBackups(names, keep = 0).shouldBeEmpty()
    }

    "nothing else in the folder is ever named for deletion" {
        val names = listOf("taxes.json", "gamerlogue-export.json", "holiday.jpg", "gamerlogue-backup-auto-notes.txt")

        obsoleteBackups(names, keep = 0).shouldBeEmpty()
    }

    "a folder with fewer backups than the limit loses none" {
        obsoleteBackups(listOf("gamerlogue-backup-auto-2026-12-01T08-00-00.json"), keep = 10).shouldBeEmpty()
    }

    "a backup's name carries a timestamp that sorts by age" {
        val morning = backupFileName("2026-12-13T08:41:07.123456Z")
        val evening = backupFileName("2026-12-13T20:05:00Z")

        morning shouldBe "gamerlogue-backup-auto-2026-12-13T08-41-07.json"
        evening shouldBe "gamerlogue-backup-auto-2026-12-13T20-05-00.json"
        (morning < evening) shouldBe true
    }
})
