package com.example.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.R
import com.example.domain.model.AppIconVariant

object AppIconManager {

    fun previewDrawableRes(variant: AppIconVariant): Pair<Int, Int> = when (variant) {
        AppIconVariant.ORIGINAL -> R.drawable.ic_launcher_background to R.drawable.ic_launcher_foreground
        AppIconVariant.DARK_ANIME -> R.drawable.ic_diablo_bg_dark_anime to R.drawable.ic_diablo_fg_dark_anime
        AppIconVariant.MINIMAL_DARK -> R.drawable.ic_diablo_bg_minimal_dark to R.drawable.ic_diablo_fg_minimal_dark
        AppIconVariant.CRIMSON_NEON -> R.drawable.ic_diablo_bg_crimson_neon to R.drawable.ic_diablo_fg_crimson_neon
        AppIconVariant.VIOLET_SHADOW -> R.drawable.ic_diablo_bg_violet_shadow to R.drawable.ic_diablo_fg_violet_shadow
    }

    fun getActiveVariant(context: Context): AppIconVariant {
        val pm = context.packageManager
        val packageName = context.packageName
        AppIconVariant.entries.forEach { variant ->
            val component = ComponentName(packageName, "$packageName${variant.aliasClassSuffix}")
            val state = runCatching { pm.getComponentEnabledSetting(component) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return variant
            }
        }
        return AppIconVariant.ORIGINAL
    }

    fun applyIconVariant(context: Context, target: AppIconVariant): Boolean {
        val pm = context.packageManager
        val packageName = context.packageName
        return runCatching {
            // Enable the selected alias first so the launcher always retains a valid MAIN/LAUNCHER entry.
            val targetComponent = ComponentName(packageName, "$packageName${target.aliasClassSuffix}")
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            AppIconVariant.entries.forEach { variant ->
                if (variant != target) {
                    val component = ComponentName(packageName, "$packageName${variant.aliasClassSuffix}")
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrDefault(false)
    }
}
