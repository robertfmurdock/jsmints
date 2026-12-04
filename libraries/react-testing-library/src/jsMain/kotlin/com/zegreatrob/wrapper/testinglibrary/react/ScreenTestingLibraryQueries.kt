package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.wrapper.testinglibrary.react.external.screen as nativeScreen

internal interface ScreenTestingLibraryQueries :
    TestingLibraryQueries,
    ScreenByRole,
    ScreenByText,
    ScreenByLabelText,
    ScreenByAltText,
    ScreenByTestId {
    companion object : ScreenTestingLibraryQueries {
        override val screen = nativeScreen
    }
}
