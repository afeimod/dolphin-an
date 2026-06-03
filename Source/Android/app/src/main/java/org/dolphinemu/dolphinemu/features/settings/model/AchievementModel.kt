// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.features.settings.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AchievementModel {
    @JvmStatic
    external fun init()

    @JvmStatic
    fun applyHostOverride(
        hostUrl: String?,
        disableHardcore: Boolean,
        restoreHardcore: Boolean = false,
        hardcoreEnabled: Boolean = false
    ) {
        StringSetting.ACHIEVEMENTS_HOST_URL.setString(
            NativeConfig.LAYER_BASE,
            hostUrl.orEmpty()
        )

        if (disableHardcore) {
            BooleanSetting.ACHIEVEMENTS_HARDCORE_ENABLED.setBoolean(
                NativeConfig.LAYER_BASE,
                false
            )
        } else if (restoreHardcore) {
            BooleanSetting.ACHIEVEMENTS_HARDCORE_ENABLED.setBoolean(
                NativeConfig.LAYER_BASE,
                hardcoreEnabled
            )
        }

        NativeConfig.save(NativeConfig.LAYER_BASE)
        reload()
    }

    suspend fun asyncLogin(password: String): Boolean {
        return withContext(Dispatchers.IO) {
            login(password)
        }
    }

    @JvmStatic
    private external fun login(password: String): Boolean

    @JvmStatic
    external fun logout()

    @JvmStatic
    external fun isHardcoreModeActive(): Boolean

    @JvmStatic
    external fun shutdown()

    @JvmStatic
    external fun reload()
}
