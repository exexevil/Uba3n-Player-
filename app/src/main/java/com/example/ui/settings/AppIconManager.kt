package com.example.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.R
import com.example.domain.model.AppIconVariant

data class AppIconPreviewSpec(
    val backgroundRes: Int,
    val foregroundRes: Int,
    val foregroundScale: Float = 1f,
    val mipmapSquareRes: Int,
    val mipmapRoundRes: Int
)

sealed class AppIconApplyResult {
    data class Success(val variant: AppIconVariant) : AppIconApplyResult()
    data class Failure(val reason: String, val cause: Throwable? = null) : AppIconApplyResult()
}

object AppIconManager {

    /**
     * Returns direct VectorDrawable or Bitmap (PNG) resource IDs safe for Jetpack Compose
     * painterResource(), never referencing <layer-list> or <adaptive-icon> XMLs.
     */
    fun previewSpec(variant: AppIconVariant): AppIconPreviewSpec = when (variant) {
        AppIconVariant.ORIGINAL -> AppIconPreviewSpec(
            backgroundRes = R.drawable.ic_launcher_background,
            foregroundRes = R.drawable.diablo_icon_original_art,
            foregroundScale = 0.72f,
            mipmapSquareRes = R.mipmap.ic_launcher,
            mipmapRoundRes = R.mipmap.ic_launcher_round
        )
        AppIconVariant.DARK_ANIME -> AppIconPreviewSpec(
            backgroundRes = R.drawable.ic_diablo_bg_dark_anime,
            foregroundRes = R.drawable.diablo_icon_dark_anime_art,
            foregroundScale = 0.72f,
            mipmapSquareRes = R.mipmap.ic_launcher_dark_anime,
            mipmapRoundRes = R.mipmap.ic_launcher_dark_anime_round
        )
        AppIconVariant.MINIMAL_DARK -> AppIconPreviewSpec(
            backgroundRes = R.drawable.ic_diablo_bg_minimal_dark,
            foregroundRes = R.drawable.ic_diablo_fg_minimal_dark,
            foregroundScale = 1.0f,
            mipmapSquareRes = R.mipmap.ic_launcher_minimal_dark,
            mipmapRoundRes = R.mipmap.ic_launcher_minimal_dark_round
        )
        AppIconVariant.CRIMSON_NEON -> AppIconPreviewSpec(
            backgroundRes = R.drawable.ic_diablo_bg_crimson_neon,
            foregroundRes = R.drawable.ic_diablo_fg_crimson_neon,
            foregroundScale = 1.0f,
            mipmapSquareRes = R.mipmap.ic_launcher_crimson_neon,
            mipmapRoundRes = R.mipmap.ic_launcher_crimson_neon_round
        )
        AppIconVariant.VIOLET_SHADOW -> AppIconPreviewSpec(
            backgroundRes = R.drawable.ic_diablo_bg_violet_shadow,
            foregroundRes = R.drawable.ic_diablo_fg_violet_shadow,
            foregroundScale = 1.0f,
            mipmapSquareRes = R.mipmap.ic_launcher_violet_shadow,
            mipmapRoundRes = R.mipmap.ic_launcher_violet_shadow_round
        )
    }

    fun previewDrawableRes(variant: AppIconVariant): Pair<Int, Int> {
        val spec = previewSpec(variant)
        return spec.backgroundRes to spec.foregroundRes
    }

    private const val MANIFEST_COMPONENT_NAMESPACE = "com.example"

    fun componentNameFor(context: Context, variant: AppIconVariant): ComponentName {
        val pkg = context.packageName
        val namespacedComponent = ComponentName(pkg, "$MANIFEST_COMPONENT_NAMESPACE${variant.aliasClassSuffix}")
        if (isComponentDeclared(context.packageManager, namespacedComponent)) {
            return namespacedComponent
        }
        val packagePrefixedComponent = ComponentName(pkg, "$pkg${variant.aliasClassSuffix}")
        return if (isComponentDeclared(context.packageManager, packagePrefixedComponent)) {
            packagePrefixedComponent
        } else {
            namespacedComponent
        }
    }

    fun hasDeclaredAlias(context: Context, variant: AppIconVariant): Boolean {
        return isComponentDeclared(context.packageManager, componentNameFor(context, variant))
    }

    private fun isComponentDeclared(pm: PackageManager, component: ComponentName): Boolean {
        val directLookup = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getActivityInfo(
                    component,
                    PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
            true
        }.getOrDefault(false)
        if (directLookup) return true

        return runCatching {
            val flags = PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    component.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(component.packageName, flags)
            }
            pkgInfo.activities?.any { it.name == component.className } == true
        }.getOrDefault(false)
    }

    fun getActiveVariant(context: Context): AppIconVariant {
        val pm = context.packageManager
        AppIconVariant.entries.forEach { variant ->
            val component = componentNameFor(context, variant)
            val state = runCatching { pm.getComponentEnabledSetting(component) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return variant
            }
        }
        // Check which alias is enabled by default in the manifest if all are DEFAULT
        val originalComponent = componentNameFor(context, AppIconVariant.ORIGINAL)
        val originalState = runCatching { pm.getComponentEnabledSetting(originalComponent) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        if (originalState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
            return AppIconVariant.ORIGINAL
        }
        return AppIconVariant.entries.firstOrNull { variant ->
            val state = runCatching {
                pm.getComponentEnabledSetting(componentNameFor(context, variant))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        } ?: AppIconVariant.ORIGINAL
    }

    fun applyIconVariant(context: Context, target: AppIconVariant): AppIconApplyResult {
        val pm = context.packageManager

        val missing = AppIconVariant.entries.firstOrNull { !hasDeclaredAlias(context, it) }
        if (missing != null) {
            return AppIconApplyResult.Failure(
                reason = "Launcher alias for ${missing.displayName} is not declared in manifest."
            )
        }

        val previousStates = AppIconVariant.entries.associateWith { variant ->
            runCatching { pm.getComponentEnabledSetting(componentNameFor(context, variant)) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }

        return try {
            // Enable the selected alias first so the launcher always keeps a valid MAIN/LAUNCHER entry.
            val targetComponent = componentNameFor(context, target)
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            AppIconVariant.entries.forEach { variant ->
                if (variant != target) {
                    pm.setComponentEnabledSetting(
                        componentNameFor(context, variant),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }

            val verified = getActiveVariant(context)
            if (verified == target) {
                AppIconApplyResult.Success(target)
            } else {
                rollbackStates(pm, context, previousStates)
                AppIconApplyResult.Failure("System launcher did not confirm ${target.displayName}.")
            }
        } catch (t: Throwable) {
            rollbackStates(pm, context, previousStates)
            AppIconApplyResult.Failure(
                reason = t.localizedMessage ?: "Unable to switch launcher icon on this device.",
                cause = t
            )
        }
    }

    private fun rollbackStates(
        pm: PackageManager,
        context: Context,
        previousStates: Map<AppIconVariant, Int>
    ) {
        runCatching {
            previousStates.forEach { (variant, state) ->
                pm.setComponentEnabledSetting(
                    componentNameFor(context, variant),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
