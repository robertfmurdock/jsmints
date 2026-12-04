package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.testmints.setup
import react.dom.html.ReactHTML.h1
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserScreenTest {

    @Test
    fun screenFindsRenderedContentInChrome() = setup(object : AutoCloseable {
        val heading = "Testing Library in Chrome"
        val rendered = TestingLibraryReact.render { h1 { +heading } }

        override fun close() {
            rendered.container.parentNode?.removeChild(rendered.container)
        }
    }) exercise {
        TestingLibraryReact.screen.getByText(heading)
    } verify { found ->
        assertEquals(heading, found.textContent)
    }
}
