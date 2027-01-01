package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.settings__service_connect
import gamerlogue.sharedui.generated.resources.settings__service_disconnect
import gamerlogue.sharedui.generated.resources.settings__service_resync_ids
import gamerlogue.sharedui.generated.resources.sync__matches
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.string

// Steam: a bundled logo, so the row loads no remote image.
private val Service = ExternalService.STEAM

@OptIn(ExperimentalTestApi::class)
class ServiceItemTest : StringSpec({
    "tapping a service that is not connected connects it" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Item(connected = false, expanded = null, canOpenProfile = true, onEvent = { events += it }) }

            onNodeWithText(string(Service.labelRes())).performClick()
            onNodeWithContentDescription(string(Res.string.settings__service_connect)).performClick()

            events shouldBe listOf("connect", "connect")
        }
    }

    "tapping a connected service with collapsible actions toggles them" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Item(connected = true, expanded = false, canOpenProfile = true, onEvent = { events += it }) }

            onNodeWithText(string(Service.labelRes())).performClick()

            events shouldBe listOf("toggle")
        }
    }

    "a connected service can be disconnected, and resynced only where that exists" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Item(connected = true, expanded = null, canOpenProfile = false, onEvent = { events += it }) }

            onNodeWithContentDescription(string(Res.string.settings__service_disconnect)).performClick()
            onNodeWithContentDescription(string(Res.string.settings__service_connect)).assertDoesNotExist()
            onNodeWithContentDescription(string(Res.string.settings__service_resync_ids)).assertDoesNotExist()

            events shouldBe listOf("disconnect")
        }

        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent {
                Item(connected = true, expanded = null, canOpenProfile = false, canResync = true, onEvent = { events += it })
            }

            onNodeWithContentDescription(string(Res.string.settings__service_resync_ids)).performClick()

            events shouldBe listOf("resync")
        }
    }

    "the actions that don't fit a narrow row are in its menu, those that do are not" {
        for ((width, isHidden) in listOf(300.dp to true, 700.dp to false)) {
            runComposeUiTest {
                val events = mutableListOf<String>()
                setContent {
                    Box(Modifier.width(width)) {
                        Item(connected = true, expanded = null, canOpenProfile = true, canResync = true, onEvent = { events += it })
                    }
                }

                onNodeWithContentDescription(string(Res.string.common__more_options)).performClick()
                val resync = onNodeWithText(string(Res.string.settings__service_resync_ids))
                if (isHidden) resync.assertIsDisplayed() else resync.assertDoesNotExist()
                onNodeWithText(string(Res.string.sync__matches)).performClick()

                events shouldBe listOf("matches")
            }
        }
    }
})

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Item(
    connected: Boolean,
    expanded: Boolean?,
    canOpenProfile: Boolean,
    canResync: Boolean = false,
    onEvent: (String) -> Unit,
) = ServiceItem(
    service = Service,
    state = LinkedServicesViewModel.ServiceState(connected = connected),
    shapes = ListItemDefaults.segmentedShapes(0, 1),
    expanded = expanded,
    onToggleExpand = { onEvent("toggle") },
    onOpenProfile = if (canOpenProfile) ({ onEvent("profile") }) else null,
    onRefreshProfile = { onEvent("refresh") },
    onConnect = { onEvent("connect") },
    onDisconnect = { onEvent("disconnect") },
    onOpenMatches = { onEvent("matches") },
    onResyncIds = if (canResync) ({ onEvent("resync") }) else null,
)
