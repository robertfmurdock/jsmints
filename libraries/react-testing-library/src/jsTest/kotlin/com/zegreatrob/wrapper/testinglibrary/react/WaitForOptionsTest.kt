package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.wrapper.testinglibrary.react.TestingLibraryReact.screen
import kotlin.test.Test

class WaitForOptionsTest {

    @Test
    fun givenOnTimeoutFindByTextFailsWithItsError() = onTimeoutErrorIsReported { screen.findByText("Missing", it) }

    @Test
    fun givenOnTimeoutFindAllByTextFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findAllByText("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindByLabelTextFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findByLabelText("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindAllByLabelTextFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findAllByLabelText("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindByAltTextFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findByAltText("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindAllByAltTextFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findAllByAltText("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindByTestIdFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findByTestId("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindAllByTestIdFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findAllByTestId("Missing", it)
    }

    @Test
    fun givenOnTimeoutFindByRoleFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findByRole("button", RoleOptions(name = "Missing"), it)
    }

    @Test
    fun givenOnTimeoutFindAllByRoleFailsWithItsError() = onTimeoutErrorIsReported {
        screen.findAllByRole("button", RoleOptions(name = "Missing"), it)
    }

    @Test
    fun givenOnTimeoutWaitForFailsWithItsError() = onTimeoutErrorIsReported {
        TestingLibraryReact.waitFor<Unit>(it) { throw Exception("Not yet") }
    }

    private fun onTimeoutErrorIsReported(query: suspend (WaitForOptions) -> Any?) = testingLibrarySetup(object {
        val timeoutError = Exception("Gave up after a short wait")
        val waitForOptions = WaitForOptions(timeout = 10, onTimeout = { timeoutError })
    }) exercise {
        runCatching { query(waitForOptions) }
    } verify { result ->
        result.exceptionOrNull()
            .assertIsEqualTo(timeoutError)
    }
}
