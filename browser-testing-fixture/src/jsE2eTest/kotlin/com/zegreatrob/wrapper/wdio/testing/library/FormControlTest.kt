package com.zegreatrob.wrapper.wdio.testing.library

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.wrapper.wdio.WebdriverElement
import kotlin.test.Test

class FormControlTest {
    @Test
    fun inputValueReflectsCurrentValue() = testingLibrarySetup {
        WebdriverElement("#form-value").setValue("updated value")
    } exercise {
        WebdriverElement("#form-value").value()
    } verify { value ->
        value.assertIsEqualTo("updated value")
    }

    @Test
    fun selectedOptionLabelUsesAttributeOrText() = testingLibrarySetup {
    } exercise {
        listOf("#explicit-label", "#text-label").map { selector ->
            WebdriverElement(selector).element("option:checked").property<String>("label")
        }
    } verify { labels ->
        labels.assertIsEqualTo(listOf("Shown label", "Text label"))
    }
}
