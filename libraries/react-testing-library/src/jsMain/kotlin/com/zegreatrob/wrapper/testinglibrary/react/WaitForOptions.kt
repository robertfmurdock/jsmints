package com.zegreatrob.wrapper.testinglibrary.react

import kotlinx.js.JsPlainObject
import org.w3c.dom.MutationObserverInit

@JsPlainObject
sealed external interface WaitForOptions {
    var timeout: Int?
    var interval: Int?
    var onTimeout: ((Throwable) -> Throwable)?
    var mutationObserverOptions: MutationObserverInit?
}
