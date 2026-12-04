package com.zegreatrob.wrapper.testinglibrary.react

import kotlinx.js.JsPlainObject

@JsPlainObject
sealed external interface RoleOptions {
    var name: String?
    var selected: Boolean?
    var description: String?
    var hidden: Boolean?
    var level: Int?
    var checked: Boolean?
    var pressed: Boolean?
    var expanded: Boolean?
    var busy: Boolean?
}
