package com.panl.installer.corepatch.hook

import com.panl.installer.corepatch.HookDiagnostics
import com.panl.installer.corepatch.XposedHelper.log

open class BaseHook {
    open val name = "BaseHook"

    private var inited = false

    open fun hook() {

    }

    fun init() {
        if (inited) return
        inited = true
        HookDiagnostics.begin(name)
        var failure: Throwable? = null
        try {
            hook()
        } catch (t: Throwable) {
            failure = t
            log("[$name] registration failed (possibly partial)", t)
        } finally {
            HookDiagnostics.finish(name, failure)
        }
        val entry = HookDiagnostics.snapshot().first { it.name == name }
        when {
            failure != null -> log("[$name] FAILED/PARTIAL: registered=${entry.methods.size}")
            entry.methods.isEmpty() -> log("[$name] NO REGISTRATION: unsupported or no matching method")
            else -> log("[$name] REGISTERED: methods=${entry.methods.size}; invocation not yet proven")
        }
    }
}
