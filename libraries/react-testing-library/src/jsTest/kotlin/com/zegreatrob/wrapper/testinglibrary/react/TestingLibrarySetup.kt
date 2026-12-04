package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.testmints.async.asyncTestTemplate
import react.create

val testingLibrarySetup = asyncTestTemplate(sharedSetup = {
    TestingLibraryReact.render(TestComponent.create())
})
