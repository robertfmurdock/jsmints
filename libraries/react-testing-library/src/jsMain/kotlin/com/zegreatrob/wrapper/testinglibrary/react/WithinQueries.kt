package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.wrapper.testinglibrary.react.external.Screen
import org.w3c.dom.Element
import com.zegreatrob.wrapper.testinglibrary.react.external.within as nativeWithin

class WithinQueries(element: Element?) : ScreenTestingLibraryQueries {
    override val screen: Screen = nativeWithin(element)
}
