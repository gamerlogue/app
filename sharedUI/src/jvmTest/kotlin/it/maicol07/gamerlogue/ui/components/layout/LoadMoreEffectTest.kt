package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class LoadMoreEffectTest : StringSpec({
    "a long list asks for more only once scrolled near its end" {
        runComposeUiTest {
            val state = LazyListState()
            val loads = AtomicInteger()
            setContent { Items(state, count = 100) { loads.incrementAndGet() } }

            onNode(hasScrollAction()).performScrollToIndex(50)
            waitForIdle()
            loads.get() shouldBe 0

            onNode(hasScrollAction()).performScrollToIndex(97)
            waitForIdle()
            loads.get() shouldBe 1
        }
    }

    "a page shorter than the screen asks for the next one each time it grows" {
        runComposeUiTest {
            val state = LazyListState()
            val count = mutableIntStateOf(3)
            val loads = AtomicInteger()
            setContent { Items(state, count = count.intValue) { loads.incrementAndGet() } }
            loads.get() shouldBe 1

            count.intValue = 6
            waitForIdle()

            loads.get() shouldBe 2
        }
    }

    "a recomposition that leaves the list as it is does not ask again" {
        runComposeUiTest {
            val state = LazyListState()
            val unrelated = mutableIntStateOf(0)
            val loads = AtomicInteger()
            setContent {
                unrelated.intValue
                Items(state, count = 3) { loads.incrementAndGet() }
            }

            unrelated.intValue = 1
            waitForIdle()

            loads.get() shouldBe 1
        }
    }

    "an empty list leaves the first page to the screen" {
        runComposeUiTest {
            val loads = AtomicInteger()
            setContent { Items(LazyListState(), count = 0) { loads.incrementAndGet() } }

            loads.get() shouldBe 0
        }
    }
})

@Composable
private fun Items(state: LazyListState, count: Int, onLoadMore: () -> Unit) {
    LazyColumn(state = state) {
        items((0 until count).toList()) { Text("item $it", Modifier.height(48.dp)) }
    }
    LoadMoreEffect(state, onLoadMore)
}
