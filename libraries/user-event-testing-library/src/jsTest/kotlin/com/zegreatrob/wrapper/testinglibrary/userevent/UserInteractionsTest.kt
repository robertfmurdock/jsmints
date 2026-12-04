package com.zegreatrob.wrapper.testinglibrary.userevent

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.async.asyncSetup
import kotlinx.browser.document
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.events.MouseEvent
import kotlin.test.Test

class UserInteractionsTest {

    @Test
    fun tabMovesFocusForwardAndBackward() = asyncSetup(InteractionFixture()) {
        first.focus()
    } exercise {
        actor.tab()
        val forward = document.activeElement
        actor.tab(shift = true)
        forward to document.activeElement
    } verify { (forward, backward) ->
        forward.assertIsEqualTo(second)
        backward.assertIsEqualTo(first)
    }

    @Test
    fun tabWithoutOptionsMovesBackwardWhenShiftIsHeld() = asyncSetup(InteractionFixture()) {
        second.focus()
        actor.keyboard("{Shift>}")
    } exercise {
        actor.tab()
        document.activeElement
    } verify { focused ->
        focused.assertIsEqualTo(first)
    }

    @Test
    fun tabWithShiftFalseMovesForwardWhenShiftIsHeld() = asyncSetup(InteractionFixture()) {
        second.focus()
        actor.keyboard("{Shift>}")
    } exercise {
        actor.tab(shift = false)
        document.activeElement
    } verify { focused ->
        focused.assertIsEqualTo(input)
    }

    @Test
    fun escapeDismissesVisibleContent() = asyncSetup(InteractionFixture()) {
        first.focus()
        first.addEventListener("keydown", { event ->
            if ((event as KeyboardEvent).key == "Escape") {
                panel.hidden = true
            }
        })
    } exercise {
        actor.keyboard("{Escape}")
    } verify {
        panel.hidden.assertIsEqualTo(true)
    }

    @Test
    fun hoverRevealsContentAndUnhoverHidesIt() = asyncSetup(InteractionFixture()) {
        panel.hidden = true
        first.addEventListener("mouseover", { panel.hidden = false })
        first.addEventListener("mouseout", { panel.hidden = true })
    } exercise {
        actor.hover(first)
        val visibleOnHover = !panel.hidden
        actor.unhover(first)
        visibleOnHover to panel.hidden
    } verify { (visibleOnHover, hiddenAfterUnhover) ->
        visibleOnHover.assertIsEqualTo(true)
        hiddenAfterUnhover.assertIsEqualTo(true)
    }

    @Test
    fun clearEmptiesAnInput() = asyncSetup(InteractionFixture()) {
        input.value = "Old value"
    } exercise {
        actor.clear(input)
    } verify {
        input.value.assertIsEqualTo("")
    }

    @Test
    fun pasteInsertsTextIntoTheFocusedInput() = asyncSetup(InteractionFixture()) {
        input.focus()
    } exercise {
        actor.paste("Pasted value")
    } verify {
        input.value.assertIsEqualTo("Pasted value")
    }

    @Test
    fun pasteWithoutTextUsesTheSessionClipboard() = asyncSetup(InteractionFixture()) {
        input.value = "Copied value"
        input.focus()
        input.select()
        actor.copy()
        input.value = ""
    } exercise {
        actor.paste()
    } verify {
        input.value.assertIsEqualTo("Copied value")
    }

    @Test
    fun cutRemovesSelectedTextAndReturnsTheClipboardData() = asyncSetup(InteractionFixture()) {
        input.value = "Selected value"
        input.focus()
        input.select()
    } exercise {
        actor.cut()
    } verify { clipboard ->
        input.value.assertIsEqualTo("")
        clipboard?.getData("text/plain").assertIsEqualTo("Selected value")
    }

    @Test
    fun doubleClickDispatchesADoubleClickEventAfterTwoClicks() = asyncSetup(InteractionFixture()) {
        recordClickEvents()
    } exercise {
        actor.dblClick(first)
    } verify {
        clickEvents.assertIsEqualTo(listOf("click" to 1, "click" to 2, "dblclick" to 2))
    }

    @Test
    fun tripleClickContinuesTheClickSequenceAfterTheDoubleClickEvent() = asyncSetup(InteractionFixture()) {
        recordClickEvents()
    } exercise {
        actor.tripleClick(first)
    } verify {
        clickEvents.assertIsEqualTo(listOf("click" to 1, "click" to 2, "dblclick" to 2, "click" to 3))
    }

    private class InteractionFixture : AutoCloseable {
        val actor = UserEvent.setup()
        val first = document.createElement("button") as HTMLButtonElement
        val second = document.createElement("button") as HTMLButtonElement
        val input = document.createElement("input") as HTMLInputElement
        val panel = document.createElement("div") as HTMLDivElement
        val clickEvents = mutableListOf<Pair<String, Int>>()
        private val container = document.createElement("div").apply {
            appendChild(first)
            appendChild(second)
            appendChild(input)
            appendChild(panel)
        }

        init {
            checkNotNull(document.body).appendChild(container)
        }

        fun recordClickEvents() {
            first.addEventListener("click", { clickEvents.add(it.type to (it as MouseEvent).detail) })
            first.addEventListener("dblclick", { clickEvents.add(it.type to (it as MouseEvent).detail) })
        }

        override fun close() {
            container.parentNode?.removeChild(container)
        }
    }
}
