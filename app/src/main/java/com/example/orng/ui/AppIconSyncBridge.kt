package com.example.orng.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class BounzeAppIconSpec(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val mipmapName: String,
    val accentColor: Color
)

object AppIconSyncBridge {

    val all16Icons: List<BounzeAppIconSpec> = listOf(
        BounzeAppIconSpec("acid_wink", "Acid Wink", "com.example.MainActivityDefault", "ic_launcher_acid_wink", Color(0xFFCCFF00)),
        BounzeAppIconSpec("pink_pop", "Pink Pop", "com.example.MainActivityPinkPop", "ic_launcher_pink_pop", Color(0xFFFF9DE2)),
        BounzeAppIconSpec("cyan_wave", "Cyan Wave", "com.example.MainActivityCyanWave", "ic_launcher_cyan_wave", Color(0xFF7CD4FF)),
        BounzeAppIconSpec("obsidian", "Obsidian", "com.example.MainActivityObsidian", "ic_launcher_obsidian", Color(0xFF222430)),
        BounzeAppIconSpec("poster_gold", "Poster Gold", "com.example.MainActivityPosterGold", "ic_launcher_poster_gold", Color(0xFFFFD84D)),
        BounzeAppIconSpec("matcha", "Matcha", "com.example.MainActivityMatcha", "ic_launcher_matcha", Color(0xFF8CFF9B)),
        BounzeAppIconSpec("lavender", "Lavender", "com.example.MainActivityLavender", "ic_launcher_lavender", Color(0xFFC7B8FF)),
        BounzeAppIconSpec("coral", "Coral", "com.example.MainActivityCoral", "ic_launcher_coral", Color(0xFFFF7A6B)),
        BounzeAppIconSpec("vinyl", "Vinyl", "com.example.MainActivityVinyl", "ic_launcher_vinyl", Color(0xFF1A1B24)),
        BounzeAppIconSpec("cyber", "Cyber", "com.example.MainActivityCyber", "ic_launcher_cyber", Color(0xFF00E5FF)),
        BounzeAppIconSpec("chrome", "Chrome", "com.example.MainActivityChrome", "ic_launcher_chrome", Color(0xFFE5E7EB)),
        BounzeAppIconSpec("cherry", "Cherry", "com.example.MainActivityCherry", "ic_launcher_cherry", Color(0xFFFF4D6D)),
        BounzeAppIconSpec("studio", "Studio", "com.example.MainActivityStudio", "ic_launcher_studio", Color(0xFFFFB547)),
        BounzeAppIconSpec("radio", "Radio", "com.example.MainActivityRadio", "ic_launcher_radio", Color(0xFFFF9F68)),
        BounzeAppIconSpec("volt", "Volt", "com.example.MainActivityVolt", "ic_launcher_volt", Color(0xFFD6FF33)),
        BounzeAppIconSpec("note", "Note", "com.example.MainActivityNote", "ic_launcher_note", Color(0xFFA8F5D4))
    )

    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    fun clearPreviewCache() {
        bitmapCache.clear()
    }

    fun findSpecByIdOrAlias(idOrAlias: String): BounzeAppIconSpec =
        all16Icons.firstOrNull {
            it.id.equals(idOrAlias, ignoreCase = true) ||
                it.aliasClassName.equals(idOrAlias, ignoreCase = true) ||
                it.mipmapName.equals(idOrAlias, ignoreCase = true)
        } ?: all16Icons.first()

    fun getCurrentlyEnabledIconSpec(context: Context): BounzeAppIconSpec {
        val pm = context.packageManager
        for (spec in all16Icons) {
            val comp = ComponentName(context.packageName, spec.aliasClassName)
            val state = runCatching { pm.getComponentEnabledSetting(comp) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return spec
            }
        }
        return all16Icons.first()
    }

    /**
     * Switches among all 16 manifest `<activity-alias>` entries safely:
     * Enables the target alias FIRST, then disables the other 15 so Android never drops
     * the app from the launcher mid-switch.
     */
    fun switchLauncherIcon(context: Context, idOrAlias: String): Boolean {
        val pm = context.packageManager
        val target = findSpecByIdOrAlias(idOrAlias)
        return runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, target.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            all16Icons.filterNot { it.aliasClassName == target.aliasClassName }.forEach { other ->
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, other.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Loads the EXACT manifest icon attached to [aliasClassName] via PackageManager and renders
     * it using Android's real 108dp -> 72dp adaptive launcher viewport.
     */
    fun loadRealAliasIconBitmap(
        context: Context,
        aliasClassName: String,
        sizePx: Int = 240
    ): ImageBitmap? {
        val key = "$aliasClassName|$sizePx"
        bitmapCache[key]?.let { return it }

        val pm = context.packageManager
        val comp = ComponentName(context.packageName, aliasClassName)
        val drawable = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getActivityInfo(
                    comp,
                    PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(comp, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
            info.loadIcon(pm)
        }.getOrNull() ?: return null

        val rendered = renderLauncherAccurateBitmap(drawable, sizePx).asImageBitmap()
        bitmapCache[key] = rendered
        return rendered
    }

    fun renderLauncherAccurateBitmap(drawable: Drawable, sizePx: Int = 240): Bitmap {
        val safePx = sizePx.coerceIn(96, 512)
        val bmp = Bitmap.createBitmap((safePx).coerceAtLeast(1), (safePx).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val fullLayerPx = (safePx * 1.5f).roundToInt()
            val inset = (fullLayerPx - safePx) / 2
            val clipPath = Path().apply {
                val r = safePx * 0.22f
                addRoundRect(RectF(0f, 0f, safePx.toFloat(), safePx.toFloat()), r, r, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            drawable.background?.let { bg ->
                bg.setBounds(-inset, -inset, safePx + inset, safePx + inset)
                bg.draw(canvas)
            }
            drawable.foreground?.let { fg ->
                fg.setBounds(-inset, -inset, safePx + inset, safePx + inset)
                fg.draw(canvas)
            }
            canvas.restore()
        } else {
            drawable.setBounds(0, 0, safePx, safePx)
            drawable.draw(canvas)
        }
        return bmp
    }
}

@Composable
fun RealManifestAppIconTile(
    spec: BounzeAppIconSpec,
    selected: Boolean,
    iconSize: Dp = 56.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val bmp = remember(spec.aliasClassName) {
        AppIconSyncBridge.loadRealAliasIconBitmap(context, spec.aliasClassName, sizePx = 224)
    }
    val cardShape = RoundedCornerShape(14.dp)
    val iconShape = RoundedCornerShape(13.dp)

    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(cardShape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface)
                .border(if (selected) 2.4.dp else 1.8.dp, tokens.palette.borderColor, cardShape)
                .bouncyClick(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(iconShape)
                    .background(spec.accentColor)
                    .border(2.dp, Color(0xFF111111), iconShape),
                contentAlignment = Alignment.Center
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = spec.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(
                text = spec.label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
