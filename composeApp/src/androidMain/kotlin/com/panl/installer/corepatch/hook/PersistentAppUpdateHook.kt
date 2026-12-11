/*
 * Adapted from HyperCeiler DisablePersistent (HyperCeiler Contributions,
 * 2023-2026), GNU Affero General Public License version 3.
 * https://github.com/ReChronoRain/HyperCeiler
 */
package com.panl.installer.corepatch.hook

import com.panl.installer.corepatch.Config
import com.panl.installer.corepatch.XposedHelper
import io.github.libxposed.api.XposedInterface

/** Only mask persistence during synchronous package preparation, never at runtime. */
object PersistentAppUpdateHook : BaseHook() {
    override val name = "PersistentAppUpdateHook"
    private val preparationDepth = ThreadLocal<Int>()

    internal class PreparationHooker : XposedInterface.Hooker {
        override fun intercept(chain: XposedInterface.Chain): Any? {
            val previous = preparationDepth.get() ?: 0
            preparationDepth.set(previous + 1)
            try {
                return chain.proceed()
            } finally {
                if (previous == 0) preparationDepth.remove()
                else preparationDepth.set(previous)
            }
        }
    }

    override fun hook() {
        val loader = XposedHelper.hostClassLoader
        val settings = loader.loadClass("com.android.server.pm.PackageSetting")
        val helper = loader.loadClass("com.android.server.pm.InstallPackageHelper")
        val persistent = settings.getDeclaredMethod("isPersistent")
        check(persistent.returnType == Boolean::class.javaPrimitiveType)
        val prepareMethods = helper.declaredMethods.filter { method ->
            (method.name == "preparePackage" || method.name == "preparePackageLI") &&
                method.parameterCount == 1 &&
                method.parameterTypes[0].name == "com.android.server.pm.InstallRequest"
        }
        check(prepareMethods.isNotEmpty()) { "No supported package preparation method" }

        // Deoptimize callers so an inlined isPersistent() cannot retain the old check.
        prepareMethods.forEach { method ->
            XposedHelper.deoptimize(method)
            XposedHelper.installHook(method, PreparationHooker())
        }
        XposedHelper.hookAfter(persistent) { callback ->
            if (callback.throwable == null && callback.result == true &&
                (preparationDepth.get() ?: 0) > 0 &&
                Config.isMiuiAllowUpdatePersistentAppEnabled()
            ) {
                callback.result = false
            }
        }
        XposedHelper.log("Persistent update hooks installed: prepare=${prepareMethods.size}, isPersistent=1")
    }
}
