package com.zegreatrob.wrapper.testinglibrary.react

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.await
import kotlinx.coroutines.promise
import kotlin.coroutines.coroutineContext
import com.zegreatrob.wrapper.testinglibrary.react.external.act as nativeAct
import com.zegreatrob.wrapper.testinglibrary.react.external.fireEvent as nativeFireEvent
import com.zegreatrob.wrapper.testinglibrary.react.external.waitFor as nativeWaitFor

object TestingLibraryReact : TestingLibraryFunctions by ScreenTestingLibraryFunctions, Within by ScreenWithin {
    val screen = object : TestingLibraryQueries by ScreenTestingLibraryQueries {}

    suspend fun <T : Any> waitFor(options: WaitForOptions = WaitForOptions(), callback: () -> T?): Unit = nativeWaitFor(callback, options).await()

    suspend fun <R> act(block: suspend () -> R) = CoroutineScope(coroutineContext).run {
        nativeAct { promise { block() } }.await()
    }

    val fireEvent = nativeFireEvent
}
