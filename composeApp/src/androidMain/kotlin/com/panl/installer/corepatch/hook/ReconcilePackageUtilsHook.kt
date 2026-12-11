package com.panl.installer.corepatch.hook

import android.annotation.SuppressLint
import android.os.Build
import com.panl.installer.corepatch.Config
import com.panl.installer.corepatch.XposedHelper
import io.github.libxposed.api.XposedInterface

object ReconcilePackageUtilsHook : BaseHook() {
    override val name = "ReconcilePackageUtilsHook"

    @SuppressLint("PrivateApi")
    override fun hook() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        // Read both preferences on every reconciliation; restore the ROM value in finally.
        val clazz = XposedHelper.hostClassLoader.loadClass("com.android.server.pm.ReconcilePackageUtils")
        val methods = clazz.declaredMethods.filter { it.name == "reconcilePackages" }
        check(methods.isNotEmpty()) { "No reconcilePackages method" }
        val field = clazz.getDeclaredField("ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS")
        check(field.type == Boolean::class.javaPrimitiveType)
        field.isAccessible = true
        val policy = ScopedSharedUserPolicy(
            read = { field.getBoolean(null) },
            write = { XposedHelper.setStaticBoolean(field, it) }
        )
        methods.forEach { method ->
            check(XposedHelper.deoptimize(method)) { "Cannot deoptimize $method" }
            XposedHelper.installHook(method, object : XposedInterface.Hooker {
                override fun intercept(chain: XposedInterface.Chain): Any? = policy.during(
                    Config.isBypassDigestEnabled() && Config.isBypassSharedUserEnabled()
                ) { chain.proceed() }
            })
        }
    }
}
