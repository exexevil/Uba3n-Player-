package com.example.ui.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AppIconVariant
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppIconSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeVariant by remember { mutableStateOf(AppIconVariant.ORIGINAL) }
    var isApplying by remember { mutableStateOf(false) }
    var applyError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val current = withContext(Dispatchers.IO) {
            AppIconManager.getActiveVariant(context)
        }
        activeVariant = current
    }

    fun selectAndApply(variant: AppIconVariant) {
        if (isApplying) return
        if (variant == activeVariant && applyError == null) {
            viewModel.showMessage("${variant.displayName} is already active.")
            return
        }
        isApplying = true
        applyError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                AppIconManager.applyIconVariant(context, variant)
            }
            isApplying = false
            when (result) {
                is AppIconApplyResult.Success -> {
                    activeVariant = result.variant
                    viewModel.updateAppIcon(result.variant)
                    viewModel.showMessage(
                        "Launcher icon switched to ${result.variant.displayName}. Your home screen will refresh shortly."
                    )
                }
                is AppIconApplyResult.Failure -> {
                    activeVariant = withContext(Dispatchers.IO) {
                        AppIconManager.getActiveVariant(context)
                    }
                    applyError = result.reason
                    viewModel.showMessage("Could not switch icon: ${result.reason}")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Custom 𝑫𝒊𝒂𝒃𝒍𝒐 App Icons",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Switch the launcher icon style shown on your home screen and app drawer. Both squircle and circular adaptive previews are rendered safely below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        applyError?.let { errorMsg ->
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_icon_error_banner"),
                accentBorderColor = Color(0xFFEF4444)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFEF4444)
                    )
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary
                    )
                }
            }
        }

        AppIconVariant.entries.forEach { variant ->
            val isSelected = activeVariant == variant
            val spec = remember(variant) { AppIconManager.previewSpec(variant) }

            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_icon_option_${variant.name.lowercase()}"),
                strong = isSelected,
                accentBorderColor = if (isSelected) tokens.primaryAccent else null,
                onClick = { selectAndApply(variant) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rounded-square adaptive preview
                    AppIconPreviewBadge(
                        spec = spec,
                        contentDescription = variant.displayName,
                        shape = RoundedCornerShape(16.dp),
                        size = 56.dp,
                        borderColor = if (isSelected) tokens.primaryAccent else tokens.borderGlass,
                        borderWidth = if (isSelected) 2.dp else 1.dp
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Circular adaptive preview
                    AppIconPreviewBadge(
                        spec = spec,
                        contentDescription = null,
                        shape = CircleShape,
                        size = 44.dp,
                        borderColor = tokens.borderGlass,
                        borderWidth = 1.dp
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = variant.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = variant.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active Icon",
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    } else if (isApplying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = tokens.primaryAccent
                        )
                    } else {
                        Button(
                            onClick = { selectAndApply(variant) },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { selectAndApply(AppIconVariant.ORIGINAL) },
            enabled = !isApplying,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("restore_default_app_icon")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Restore Default Diablo Signature Icon")
        }
    }
}

@Composable
private fun AppIconPreviewBadge(
    spec: AppIconPreviewSpec,
    contentDescription: String?,
    shape: androidx.compose.ui.graphics.Shape,
    size: Dp,
    borderColor: Color,
    borderWidth: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF09060E))
            .border(width = borderWidth, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        SafeDrawableBitmapImage(
            resId = spec.backgroundRes,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        SafeDrawableBitmapImage(
            resId = spec.foregroundRes,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(spec.foregroundScale)
        )
    }
}

/**
 * Loads ANY Android drawable resource (VectorDrawable, PNG/JPG, LayerDrawable, AdaptiveIconDrawable)
 * safely into a bounded 144x144 ImageBitmap off the main thread so Compose never crashes with
 * IllegalArgumentException on unsupported XML drawable types.
 */
@Composable
private fun SafeDrawableBitmapImage(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmapState by produceState<ImageBitmap?>(initialValue = null, key1 = resId) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val drawable = ContextCompat.getDrawable(context, resId) ?: return@runCatching null
                val targetPx = 144
                val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, targetPx, targetPx)
                drawable.draw(canvas)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }

    val bmp = bitmapState
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}
