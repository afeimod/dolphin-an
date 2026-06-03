// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.features.retroachievements

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import java.net.URI
import java.util.Locale
import org.dolphinemu.dolphinemu.features.settings.model.AchievementModel

class RetroAchievementsHostOverrideReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val packageName = context.packageName

        when (intent.action) {
            "$packageName$ACTION_SET_HOST_OVERRIDE_SUFFIX" -> setHostOverride(context, intent)
            "$packageName$ACTION_CLEAR_HOST_OVERRIDE_SUFFIX" -> clearHostOverride(context)
        }
    }

    private fun setHostOverride(context: Context, intent: Intent) {
        val hostUrl = normalizeHostUrl(intent.getStringExtra(EXTRA_HOST)) ?: run {
            resultCode = Activity.RESULT_CANCELED
            return
        }

        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val hasExistingOverride = StringSettingAccessor.hostUrl().isNotBlank()

        if (!hasExistingOverride) {
            preferences.edit {
                putBoolean(HARDCORE_RESTORE_PRESENT_KEY, true)
                putBoolean(HARDCORE_RESTORE_VALUE_KEY, BooleanSettingAccessor.hardcoreEnabled())
            }
        }

        AchievementModel.applyHostOverride(hostUrl, disableHardcore = true)
        resultCode = Activity.RESULT_OK
    }

    private fun clearHostOverride(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val restoreHardcore = preferences.getBoolean(HARDCORE_RESTORE_VALUE_KEY, false)
        val hasRestoreValue = preferences.getBoolean(HARDCORE_RESTORE_PRESENT_KEY, false)

        AchievementModel.applyHostOverride(
            hostUrl = null,
            disableHardcore = false,
            restoreHardcore = hasRestoreValue,
            hardcoreEnabled = restoreHardcore
        )

        preferences.edit {
            remove(HARDCORE_RESTORE_PRESENT_KEY)
            remove(HARDCORE_RESTORE_VALUE_KEY)
        }

        resultCode = Activity.RESULT_OK
    }

    private fun normalizeHostUrl(value: String?): String? {
        val trimmedValue = value?.trim().orEmpty()

        if (trimmedValue.isEmpty()) {
            return null
        }

        val candidate = if ("://" in trimmedValue) trimmedValue else "http://$trimmedValue"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
        val host = uri.host?.lowercase(Locale.US) ?: return null

        if (scheme != "http") {
            return null
        }

        if (host != "127.0.0.1" && host != "localhost") {
            return null
        }

        if (uri.port !in 1..65535) {
            return null
        }

        if (!uri.rawPath.isNullOrEmpty() && uri.rawPath != "/") {
            return null
        }

        if (uri.rawQuery != null || uri.rawFragment != null || uri.userInfo != null) {
            return null
        }

        return "$host:${uri.port}"
    }

    private object StringSettingAccessor {
        fun hostUrl(): String =
            org.dolphinemu.dolphinemu.features.settings.model.StringSetting.ACHIEVEMENTS_HOST_URL.string
    }

    private object BooleanSettingAccessor {
        fun hardcoreEnabled(): Boolean =
            org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting.ACHIEVEMENTS_HARDCORE_ENABLED.boolean
    }

    companion object {
        private const val ACTION_SET_HOST_OVERRIDE_SUFFIX =
            ".action.SET_RETROACHIEVEMENTS_HOST_OVERRIDE"
        private const val ACTION_CLEAR_HOST_OVERRIDE_SUFFIX =
            ".action.CLEAR_RETROACHIEVEMENTS_HOST_OVERRIDE"
        private const val HARDCORE_RESTORE_PRESENT_KEY =
            "retroachievements_host_override_hardcore_restore_present"
        private const val HARDCORE_RESTORE_VALUE_KEY =
            "retroachievements_host_override_hardcore_restore_value"

        const val EXTRA_HOST = "host"
    }
}
