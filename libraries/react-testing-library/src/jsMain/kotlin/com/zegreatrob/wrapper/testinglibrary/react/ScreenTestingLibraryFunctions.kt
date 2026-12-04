package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.wrapper.testinglibrary.react.external.RenderOptions
import react.ChildrenBuilder
import react.Fragment
import react.ReactDsl
import react.ReactNode
import react.create
import com.zegreatrob.wrapper.testinglibrary.react.external.render as nativeRender

internal object ScreenTestingLibraryFunctions : TestingLibraryFunctions {
    override fun render(node: ReactNode) = nativeRender(node)
    override fun render(node: ReactNode, options: RenderOptions) = nativeRender(node, options)
    override fun render(block: @ReactDsl ChildrenBuilder.() -> Unit) = render(Fragment.create(block))
    override fun render(options: RenderOptions, block: @ReactDsl ChildrenBuilder.() -> Unit) = render(Fragment.create(block), options)
}
