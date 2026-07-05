package com.ahmedadeltito.catalog.kernel

import android.util.Log
import com.ahmedadeltito.catalog.data.decorator.LogSink

/**
 * Android-backed implementation of the [LogSink] abstraction. Lives in :kernel because it's the
 * only module allowed to bridge :catalog-impl (pure Kotlin) to `android.util.Log`.
 *
 * Object rather than class — logging has no per-instance state.
 */
object AndroidLogSink : LogSink {
    override fun d(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun w(tag: String, message: String) {
        Log.w(tag, message)
    }
}
