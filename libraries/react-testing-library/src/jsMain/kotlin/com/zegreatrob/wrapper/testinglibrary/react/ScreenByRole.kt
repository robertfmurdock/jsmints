package com.zegreatrob.wrapper.testinglibrary.react

import com.zegreatrob.wrapper.testinglibrary.react.external.Screen
import kotlinx.coroutines.await

interface ScreenByRole : ByRole {

    val screen: Screen

    override fun getByRole(role: String, options: RoleOptions) = screen.getByRole(role, options)

    override suspend fun findByRole(role: String, options: RoleOptions, waitForOptions: WaitForOptions) = screen.findByRole(role, options, waitForOptions).await()

    override fun queryByRole(role: String, options: RoleOptions) = screen.queryByRole(role, options)

    override fun getAllByRole(role: String, options: RoleOptions) = screen.getAllByRole(role, options)

    override fun queryAllByRole(role: String, options: RoleOptions) = screen.queryAllByRole(role, options)

    override suspend fun findAllByRole(role: String, options: RoleOptions, waitForOptions: WaitForOptions) = screen.findAllByRole(role, options, waitForOptions).await()
}
