package com.zegreatrob.wrapper.testinglibrary.userevent

import com.zegreatrob.wrapper.testinglibrary.userevent.external.TLUserEvent
import com.zegreatrob.wrapper.testinglibrary.userevent.external.userEvent
import kotlinx.coroutines.await
import org.w3c.dom.HTMLElement
import kotlin.js.json

class UserEvent private constructor(private val innerUser: TLUserEvent) {

    suspend fun click(element: HTMLElement?) = innerUser.click(element).await()
    suspend fun type(element: HTMLElement?, text: String) = innerUser.type(element, text).await()
    suspend fun selectOptions(element: HTMLElement, vararg value: String) = innerUser.selectOptions(element, value)
        .await()

    /** Presses Tab using the session's current modifiers. A held Shift key moves focus backward. */
    suspend fun tab() = innerUser.tab().await()

    /**
     * Presses Shift+Tab when [shift] is true. Passing `shift = false` releases
     * any held Shift key before pressing Tab to move focus forward.
     */
    suspend fun tab(shift: Boolean) = innerUser.tab(json("shift" to shift)).await()
    suspend fun keyboard(text: String) = innerUser.keyboard(text).await()
    suspend fun hover(element: HTMLElement) = innerUser.hover(element).await()
    suspend fun unhover(element: HTMLElement) = innerUser.unhover(element).await()

    suspend fun clear(element: HTMLElement) = innerUser.clear(element).await()
    suspend fun dblClick(element: HTMLElement) = innerUser.dblClick(element).await()
    suspend fun tripleClick(element: HTMLElement) = innerUser.tripleClick(element).await()
    suspend fun copy() = innerUser.copy().await()
    suspend fun cut() = innerUser.cut().await()
    suspend fun paste() = innerUser.paste().await()
    suspend fun paste(text: String) = innerUser.paste(text).await()

    companion object {
        fun setup() = UserEvent(userEvent.setup())
    }
}
