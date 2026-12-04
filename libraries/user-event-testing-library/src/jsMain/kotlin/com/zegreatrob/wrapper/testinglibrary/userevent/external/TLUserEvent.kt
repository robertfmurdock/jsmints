package com.zegreatrob.wrapper.testinglibrary.userevent.external

import org.w3c.dom.DataTransfer
import org.w3c.dom.HTMLElement
import kotlin.js.Json
import kotlin.js.Promise

internal external interface TLUserEvent {
    fun click(element: HTMLElement?): Promise<Unit>
    fun type(element: HTMLElement?, text: String): Promise<Unit>
    fun tab(options: Json = definedExternally): Promise<Unit>
    fun keyboard(text: String): Promise<Unit>
    fun hover(element: HTMLElement): Promise<Unit>
    fun unhover(element: HTMLElement): Promise<Unit>
    fun clear(element: HTMLElement): Promise<Unit>
    fun dblClick(element: HTMLElement): Promise<Unit>
    fun tripleClick(element: HTMLElement): Promise<Unit>
    fun copy(): Promise<DataTransfer?>
    fun cut(): Promise<DataTransfer?>
    fun paste(text: String = definedExternally): Promise<Unit>
    fun selectOptions(element: HTMLElement, values: Array<out String>): Promise<Unit>
}
