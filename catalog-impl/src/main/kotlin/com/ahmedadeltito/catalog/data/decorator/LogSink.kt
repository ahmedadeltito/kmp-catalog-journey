package com.ahmedadeltito.catalog.data.decorator

/**
 * Platform-neutral log seam. :catalog-impl uses this so it doesn't have to import
 * `android.util.Log` — that would drag Android into what should be a pure Kotlin module.
 *
 * :kernel wires in an Android-backed implementation for production. Tests substitute a
 * recording sink to assert what was logged without pulling in Robolectric.
 */
interface LogSink {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String)

    companion object {
        /** Writes to stdout / stderr. Safe default for tests and non-Android contexts. */
        val System: LogSink = SystemLogSink
    }
}

private object SystemLogSink : LogSink {
    override fun d(tag: String, message: String) {
        println("D/$tag: $message")
    }

    override fun w(tag: String, message: String) {
        java.lang.System.err.println("W/$tag: $message")
    }
}
