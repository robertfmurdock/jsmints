@file:JsModule("@testing-library/react")

package com.zegreatrob.wrapper.testinglibrary.react.external

import org.w3c.dom.Element
import react.ReactNode
import kotlin.js.Promise

internal external val screen: Screen
internal external val fireEvent: FireEvent
internal external fun render(node: ReactNode, options: RenderOptions = definedExternally): Result
internal external fun within(element: Element?): Screen
internal external fun waitFor(callback: () -> Any?): Promise<Unit>
internal external fun act(block: () -> Promise<Any?>): Promise<Any?>
