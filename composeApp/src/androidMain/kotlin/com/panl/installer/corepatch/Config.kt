package com.panl.installer.corepatch

import com.panl.installer.corepatch.XposedHelper.prefs

object Config {
    const val BYPASS_DOWNGRADE = "downgrade"
    const val BYPASS_VERIFICATION = "bypass_verification"
    const val BYPASS_RESOURCE_ARSC_RESTRICTIONS = "bypass_resource_arsc_restrictions"
    const val BYPASS_DIGEST = "bypass_digest"
    const val BYPASS_EXACT_SIGNATURE_MATCH = "bypass_exact_sig_match"
    const val USE_PREVIOUS_SIGNATURES = "use_previous_signatures"
    const val ALLOW_HIDDEN_APIS_FOR_SYSTEM_APPS = "allow_hidden_apis_for_system_apps"
    const val BYPASS_SHARED_USER = "bypass_shared_user"
    const val DISABLE_VERIFICATION_AGENT = "disable_verification_agent"

    // HyperCeiler's MIUI/HyperOS PackageManagerServiceImpl extension hooks.
    const val MIUI_BYPASS_ISOLATION_VIOLATION = "miui_bypass_isolation_violation"
    const val MIUI_ALLOW_UPDATE_SYSTEM_APP = "miui_allow_update_system_app"
    const val MIUI_ALLOW_UPDATE_PERSISTENT_APP = "miui_allow_update_persistent_app"

    /** 模块把开关状态发布到 Settings.Global 的这个键里，给应用侧读。 */
    const val GLOBAL_STATE_KEY = "pui_corepatch_state"

    val allConfig = arrayOf(
        BYPASS_DOWNGRADE,
        BYPASS_VERIFICATION,
        BYPASS_RESOURCE_ARSC_RESTRICTIONS,
        BYPASS_DIGEST,
        BYPASS_EXACT_SIGNATURE_MATCH,
        USE_PREVIOUS_SIGNATURES,
        ALLOW_HIDDEN_APIS_FOR_SYSTEM_APPS,
        BYPASS_SHARED_USER,
        DISABLE_VERIFICATION_AGENT,
        MIUI_BYPASS_ISOLATION_VIOLATION,
        MIUI_ALLOW_UPDATE_SYSTEM_APP,
        MIUI_ALLOW_UPDATE_PERSISTENT_APP
    )

    /** "downgrade=1;bypass_verification=0;…"，应用侧解析这个串来显示真实开关。 */
    fun snapshot(): String = allConfig.joinToString(";") { key ->
        "$key=" + if (prefs.getBoolean(key, false)) "1" else "0"
    }

    fun printAllConfig() {
        allConfig.forEach {
            XposedHelper.log("$it: ${prefs.getBoolean(it, false)}")
        }
    }

    fun isBypassDowngradeEnabled(): Boolean {
        return prefs.getBoolean(BYPASS_DOWNGRADE, false)
    }

    fun isBypassVerificationEnabled(): Boolean {
        return prefs.getBoolean(BYPASS_VERIFICATION, false)
    }

    fun isBypassResourceArscRestrictionsEnabled(): Boolean {
        return prefs.getBoolean(BYPASS_RESOURCE_ARSC_RESTRICTIONS, false)
    }

    fun isBypassDigestEnabled(): Boolean {
        return prefs.getBoolean(BYPASS_DIGEST, false)
    }

    fun isBypassExactSignatureMatch(): Boolean {
        return prefs.getBoolean(BYPASS_EXACT_SIGNATURE_MATCH, false)
    }

    fun isUsePreviousSignaturesEnabled(): Boolean {
        return prefs.getBoolean(USE_PREVIOUS_SIGNATURES, false)
    }

    fun isAllowHiddenApisForSystemAppsEnabled(): Boolean {
        return prefs.getBoolean(ALLOW_HIDDEN_APIS_FOR_SYSTEM_APPS, false)
    }

    fun isBypassSharedUserEnabled(): Boolean {
        return prefs.getBoolean(BYPASS_SHARED_USER, false)
    }

    fun isDisableVerificationAgentEnabled(): Boolean {
        return prefs.getBoolean(DISABLE_VERIFICATION_AGENT, false)
    }

    fun isMiuiBypassIsolationViolationEnabled(): Boolean {
        return prefs.getBoolean(MIUI_BYPASS_ISOLATION_VIOLATION, false)
    }

    fun isMiuiAllowUpdateSystemAppEnabled(): Boolean {
        return prefs.getBoolean(MIUI_ALLOW_UPDATE_SYSTEM_APP, false)
    }

    fun isMiuiAllowUpdatePersistentAppEnabled(): Boolean {
        return prefs.getBoolean(MIUI_ALLOW_UPDATE_PERSISTENT_APP, false)
    }

    fun getConfig(key: String): Boolean {
        return CorePatchPrefs.get(key)
    }

    fun setConfig(key: String, value: Boolean) {
        CorePatchPrefs.set(key, value)
    }
}
