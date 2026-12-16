package it.maicol07.gamerlogue.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalTestApi::class)
class ConnectedButtonGroupTest : StringSpec({
    "picking an option reports it" {
        runComposeUiTest {
            val picked = mutableListOf<String?>()
            setContent { SingleSelect(selected = null, onSelectedChange = { picked += it }) }

            onNodeWithText("one").performClick()

            picked shouldBe listOf("one")
        }
    }

    "clicking the selected option clears the selection when that is allowed" {
        runComposeUiTest {
            val picked = mutableListOf<String?>()
            setContent { SingleSelect(selected = "one", onSelectedChange = { picked += it }) }

            onNodeWithText("one").performClick()

            picked shouldBe listOf(null)
        }
    }

    "clicking the selected option does nothing when the group cannot be cleared" {
        runComposeUiTest {
            val picked = mutableListOf<String?>()
            setContent {
                SingleSelect(selected = "one", deselectable = false, onSelectedChange = { picked += it })
            }

            onNodeWithText("one").performClick()

            picked shouldBe emptyList()
        }
    }

    "the selection follows the state it is given" {
        runComposeUiTest {
            setContent {
                var selected by remember { mutableStateOf<String?>(null) }
                SingleSelect(selected = selected, onSelectedChange = { selected = it })
            }

            onNodeWithText("two").assertIsOff().performClick()

            onNodeWithText("two").assertIsOn()
            onNodeWithText("one").assertIsOff()
        }
    }

    "a disabled option cannot be picked" {
        runComposeUiTest {
            val picked = mutableListOf<String?>()
            setContent {
                SingleSelect(
                    selected = null,
                    onSelectedChange = { picked += it },
                    toggleButtonEnabled = { it != "two" }
                )
            }

            onNodeWithText("two").assertIsNotEnabled()
            picked shouldBe emptyList()
        }
    }

    "a single-choice group announces itself as a radio button and a multi-choice one as a checkbox" {
        runComposeUiTest {
            setContent { SingleSelect(selected = null, onSelectedChange = {}) }

            onNodeWithText("one").assert(hasRole(Role.RadioButton))
        }

        runComposeUiTest {
            setContent {
                ConnectedButtonGroup(
                    options = Options,
                    checked = { false },
                    onCheckedChange = { _, _ -> },
                    toggleButtonText = { it },
                    multiple = true
                )
            }

            onNodeWithText("one").assert(hasRole(Role.Checkbox))
        }
    }
})

private val Options = listOf("one", "two")

private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

@androidx.compose.runtime.Composable
private fun SingleSelect(
    selected: String?,
    onSelectedChange: (String?) -> Unit,
    deselectable: Boolean = true,
    toggleButtonEnabled: (String) -> Boolean = { true },
) = SingleSelectConnectedButtonGroup(
    options = Options,
    selected = selected,
    onSelectedChange = onSelectedChange,
    toggleButtonText = { it },
    toggleButtonEnabled = toggleButtonEnabled,
    deselectable = deselectable,
)
