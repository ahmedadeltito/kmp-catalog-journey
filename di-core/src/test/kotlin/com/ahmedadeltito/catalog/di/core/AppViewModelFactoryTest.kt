package com.ahmedadeltito.catalog.di.core

import androidx.lifecycle.ViewModel
import com.google.common.truth.Truth.assertThat
import javax.inject.Provider
import org.junit.Test

class AppViewModelFactoryTest {

    private class FakeViewModel : ViewModel()
    private class UnregisteredViewModel : ViewModel()

    @Test
    fun `hands back the ViewModel from the matching provider`() {
        val fake = FakeViewModel()
        val factory = AppViewModelFactory(
            providers = mapOf(FakeViewModel::class.java to Provider { fake as ViewModel })
        )

        val created = factory.create(FakeViewModel::class.java)

        // Provider returns the same instance every call — the factory doesn't cache; that's
        // ViewModelStore's job. This assertion just proves the plumbing.
        assertThat(created).isSameInstanceAs(fake)
    }

    @Test
    fun `throws a helpful error when no binding exists`() {
        val factory = AppViewModelFactory(providers = emptyMap())

        val error = runCatching { factory.create(UnregisteredViewModel::class.java) }
            .exceptionOrNull()

        assertThat(error).isInstanceOf(IllegalStateException::class.java)
        // The message names the missing VM AND tells the reader exactly which annotation
        // combo to add. Diagnostic-quality error messages save review time.
        assertThat(error!!.message).contains("UnregisteredViewModel")
        assertThat(error.message).contains("@ViewModelKey")
    }

    @Test
    fun `resolves each key to its own provider`() {
        val a = FakeViewModel()
        val b = UnregisteredViewModel()
        val factory = AppViewModelFactory(
            providers = mapOf(
                FakeViewModel::class.java to Provider { a as ViewModel },
                UnregisteredViewModel::class.java to Provider { b as ViewModel }
            )
        )

        assertThat(factory.create(FakeViewModel::class.java)).isSameInstanceAs(a)
        assertThat(factory.create(UnregisteredViewModel::class.java)).isSameInstanceAs(b)
    }
}
