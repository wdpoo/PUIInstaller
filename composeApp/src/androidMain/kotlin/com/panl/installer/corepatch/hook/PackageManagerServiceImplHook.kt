package com.panl.installer.corepatch.hook

import com.panl.installer.corepatch.Config
import com.panl.installer.corepatch.XposedHelper.hookBefore
import com.panl.installer.corepatch.XposedHelper.hostClassLoader
import com.panl.installer.corepatch.XposedHelper.log

/**
 * MIUI/HyperOS package-manager extensions used by HyperCeiler's core patch.
 *
 * These classes are optional vendor additions. On AOSP the class is absent and
 * this hook becomes a no-op; on MIUI/HyperOS the methods are hooked only when
 * their vendor implementation is present.
 */
object PackageManagerServiceImplHook : BaseHook() {
    override val name = "PackageManagerServiceImplHook"

    override fun hook() {
        val serviceClass = runCatching {
            hostClassLoader.loadClass("com.android.server.pm.PackageManagerServiceImpl")
        }.getOrNull() ?: return

        var isolationHooks = 0
        serviceClass.declaredMethods
            .filter { method ->
                method.name == "verifyIsolationViolation" &&
                    method.returnType == Void.TYPE &&
                    method.parameterCount == 2 &&
                    method.parameterTypes[0].name.endsWith("ParsedPackage") &&
                    method.parameterTypes[1].name == "com.android.server.pm.InstallSource"
            }
            .forEach { method ->
                hookBefore(method) { callback ->
                    if (Config.isMiuiBypassIsolationViolationEnabled()) {
                        // HyperCeiler: bypass the MIUI/HyperOS isolation check.
                        callback.returnAndSkip(null)
                    }
                }
                isolationHooks++
            }

        var updateHooks = 0
        serviceClass.declaredMethods
            .filter { method ->
                method.name == "canBeUpdate" &&
                    method.returnType == Void.TYPE &&
                    method.parameterCount == 1 &&
                    method.parameterTypes[0] == String::class.java
            }
            .forEach { method ->
                hookBefore(method) { callback ->
                    if (Config.isMiuiAllowUpdateSystemAppEnabled()) {
                        // HyperCeiler: allow updating a system package.
                        callback.returnAndSkip(null)
                    }
                }
                updateHooks++
            }

        log("MIUI hooks installed: verifyIsolationViolation=$isolationHooks, canBeUpdate=$updateHooks")
    }
}
