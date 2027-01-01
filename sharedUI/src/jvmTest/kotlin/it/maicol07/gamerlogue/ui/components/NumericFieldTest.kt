package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalTestApi::class)
class NumericFieldTest : StringSpec({
    "a rejected character leaves the accepted ones" {
        runComposeUiTest {
            val state = TextFieldState()
            setContent { NumericField(state = state, label = "Hours") }

            "12a".forEach { onNodeWithText("Hours").performTextInput(it.toString()) }

            state.text.toString() shouldBe "12"
        }
    }

    "decimals pass when allowed" {
        runComposeUiTest {
            val state = TextFieldState()
            setContent { NumericField(state = state, label = "Hours", allowDecimals = true) }

            "1.5".forEach { onNodeWithText("Hours").performTextInput(it.toString()) }

            state.text.toString() shouldBe "1.5"
        }
    }

    "the decimal separator is rejected when decimals are off" {
        runComposeUiTest {
            val state = TextFieldState()
            setContent { NumericField(state = state, label = "Hours", allowDecimals = false) }

            "1.5".forEach { onNodeWithText("Hours").performTextInput(it.toString()) }

            state.text.toString() shouldBe "15"
        }
    }

    "a digit that exceeds the maximum is rejected" {
        runComposeUiTest {
            val state = TextFieldState()
            setContent { NumericField(state = state, label = "Minutes", allowDecimals = false, max = 59) }

            "75".forEach { onNodeWithText("Minutes").performTextInput(it.toString()) }

            state.text.toString() shouldBe "7"
        }
    }
})
