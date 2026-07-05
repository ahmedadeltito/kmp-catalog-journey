package com.ahmedadeltito.catalog.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * JUnit4 rule that swaps `Dispatchers.Main` for a controllable `TestDispatcher`. Any ViewModel
 * that launches into `viewModelScope` (which uses `Dispatchers.Main.immediate` under the hood)
 * needs this — without it, tests either hang or fail with "Module with the Main dispatcher had
 * failed to initialize".
 *
 * Usage:
 *   @get:Rule val mainDispatcherRule = MainDispatcherRule()
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
