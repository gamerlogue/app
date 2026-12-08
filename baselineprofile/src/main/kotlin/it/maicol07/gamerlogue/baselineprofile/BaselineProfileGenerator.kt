package it.maicol07.gamerlogue.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The code a cold start runs, compiled ahead of time on install. Signed out, as the generating device is: the screens
 * behind sign-in are left to the JIT.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(
        packageName = InstrumentationRegistry.getArguments().getString("appPackageName")!!,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
    }
}
