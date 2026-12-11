package com.panl.installer.corepatch

import java.lang.reflect.Executable

/** Registration evidence only; it must never be presented as a successful install. */
object HookDiagnostics {
    data class Entry(
        val name: String,
        val methods: Set<String>,
        val invoked: Set<String>,
        val error: String?,
        val finished: Boolean
    )

    private data class MutableEntry(
        val methods: MutableSet<String> = linkedSetOf(),
        val invoked: MutableSet<String> = linkedSetOf(),
        var error: String? = null,
        var finished: Boolean = false
    )

    private val entries = linkedMapOf<String, MutableEntry>()
    private val owner = ThreadLocal<String>()

    @Synchronized
    fun begin(name: String) {
        entries[name] = MutableEntry()
        owner.set(name)
    }

    fun currentOwner(): String? = owner.get()

    @Synchronized
    fun registered(name: String?, method: Executable) {
        if (name != null) entries.getValue(name).methods.add(method.toString())
    }

    /** True only on the first observed invocation, to keep framework logs bounded. */
    @Synchronized
    fun invoked(name: String?, method: Executable): Boolean =
        name != null && entries.getValue(name).invoked.add(method.toString())

    @Synchronized
    fun finish(name: String, failure: Throwable?) {
        entries.getValue(name).apply {
            error = failure?.let { "${it.javaClass.simpleName}: ${it.message}" }
            finished = true
        }
        owner.remove()
    }

    @Synchronized
    fun snapshot(): List<Entry> = entries.map { (name, value) ->
        Entry(name, value.methods.toSet(), value.invoked.toSet(), value.error, value.finished)
    }
}
