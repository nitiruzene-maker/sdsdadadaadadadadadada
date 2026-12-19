package com.vpet.draculaura.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource

/**
 * Resolve PNGs em app/src/main/res/drawable-nodpi/ com fallbacks automáticos.
 * Quando você exporta o projeto pelo app web, seus PNGs enviados na aba Sprites
 * já vão copiados automaticamente nessa pasta!
 */
object SpriteRegistry {
    const val IS_PIXEL_ART: Boolean = true
    const val FRAME_INTERVAL_MS: Long = 500L
    const val PET_DISPLAY_SCALE: Float = 1.10f

    fun resolveDrawableId(context: Context, name: String): Int {
        val exact = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (exact != 0) return exact

        val fallback = when {
            name.startsWith("food_lollipop") || name.startsWith("food_cherry_juice") -> "prop_sweet"
            name.startsWith("food_") -> "prop_meal"
            name.startsWith("witch_") -> name.replaceFirst("witch_", "drac_")
            name.startsWith("heart_") -> name.replaceFirst("heart_", "drac_")
            name.startsWith("dots_") -> name.replaceFirst("dots_", "drac_")
            name.startsWith("secret_") -> name.replaceFirst("secret_", "drac_")
            else -> null
        }
        return if (fallback != null) {
            context.resources.getIdentifier(fallback, "drawable", context.packageName)
        } else {
            0
        }
    }
}

@Composable
fun PetSprite(
    name: String,
    flipX: Boolean = false,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    val drawableId = remember(name) { SpriteRegistry.resolveDrawableId(context, name) }
    val scale = SpriteRegistry.PET_DISPLAY_SCALE
    val quality = if (SpriteRegistry.IS_PIXEL_ART) FilterQuality.None else FilterQuality.Medium

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = if (flipX) -scale else scale
            scaleY = scale
        },
        contentAlignment = Alignment.Center
    ) {
        if (drawableId != 0) {
            val bitmap = ImageBitmap.imageResource(id = drawableId)
            Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = contentScale,
                filterQuality = quality,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PlaceholderCanvasSprite(name = name, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PlaceholderCanvasSprite(name: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            when {
                name == "bg_room_day" -> {
                    drawRect(color = Color(0xFFFFE4F2))
                    val stripe = w / 10f
                    for (i in 0..9 step 2) {
                        drawRect(
                            color = Color(0xFFFFD1E8),
                            topLeft = Offset(i * stripe, 0f),
                            size = Size(stripe, h * 0.72f)
                        )
                    }
                    drawRect(
                        color = Color(0xFFF3C6A5),
                        topLeft = Offset(0f, h * 0.72f),
                        size = Size(w, h * 0.28f)
                    )
                    drawRoundRect(
                        color = Color(0xFFBEE9FA),
                        topLeft = Offset(cx - w * 0.16f, h * 0.14f),
                        size = Size(w * 0.32f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                    drawRoundRect(
                        color = Color(0xFF5E2B4D),
                        topLeft = Offset(cx - w * 0.16f, h * 0.14f),
                        size = Size(w * 0.32f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                        style = Stroke(width = 6f)
                    )
                    drawOval(
                        color = Color(0xFFFFB8DC),
                        topLeft = Offset(cx - w * 0.24f, h * 0.78f),
                        size = Size(w * 0.48f, h * 0.15f)
                    )
                }

                name == "game_runner_bg" -> {
                    drawRect(color = Color(0xFFFFDCEB))
                    drawCircle(color = Color(0xFFFFF5FA), radius = w * 0.16f, center = Offset(w * 0.8f, h * 0.22f))
                    drawOval(color = Color(0xFFFFC1DF), topLeft = Offset(0f, h * 0.56f), size = Size(w * 0.55f, h * 0.36f))
                    drawOval(color = Color(0xFFFFB0D7), topLeft = Offset(w * 0.45f, h * 0.5f), size = Size(w * 0.6f, h * 0.42f))
                }

                name == "game_runner_ground" -> {
                    drawRect(color = Color(0xFF3A1233))
                    drawRect(color = Color(0xFFFF4DA6), topLeft = Offset(0f, 0f), size = Size(w, h * 0.26f))
                }

                name == "game_hole" -> {
                    drawOval(color = Color(0xFF1A0516), topLeft = Offset(0f, 0f), size = Size(w, h))
                    drawOval(color = Color(0xFF3B0E32), topLeft = Offset(w * 0.1f, h * 0.12f), size = Size(w * 0.8f, h * 0.76f))
                }

                name == "game_card_back" -> {
                    drawRoundRect(
                        color = Color(0xFFFF2A8E),
                        topLeft = Offset(w * 0.06f, h * 0.06f),
                        size = Size(w * 0.88f, h * 0.88f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawRoundRect(
                        color = Color(0xFF1F071A),
                        topLeft = Offset(w * 0.06f, h * 0.06f),
                        size = Size(w * 0.88f, h * 0.88f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                        style = Stroke(width = 4f)
                    )
                    drawCircle(color = Color(0xFFFFE4F2), radius = minOf(w, h) * 0.18f, center = Offset(cx, cy))
                }

                name == "prop_coin" -> {
                    drawCircle(color = Color(0xFFF59E0B), radius = minOf(w, h) * 0.44f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFFDE047), radius = minOf(w, h) * 0.34f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFF78350F), radius = minOf(w, h) * 0.44f, center = Offset(cx, cy), style = Stroke(width = 4f))
                    drawCircle(color = Color(0xFFEC4899), radius = minOf(w, h) * 0.14f, center = Offset(cx, cy))
                }

                name.startsWith("food_") || name == "prop_meal" || name == "prop_sweet" -> {
                    val col = when (name) {
                        "food_salad" -> Color(0xFF4ADE80)
                        "food_fruits" -> Color(0xFFFB7185)
                        "food_boba" -> Color(0xFFC084FC)
                        "food_iron" -> Color(0xFF60A5FA)
                        "food_lollipop", "prop_sweet" -> Color(0xFFFF4DA6)
                        "food_cherry_juice" -> Color(0xFFE11D48)
                        else -> Color(0xFFFBBF24)
                    }
                    if (name == "food_lollipop" || name == "prop_sweet") {
                        drawLine(
                            color = Color(0xFF1F071A),
                            start = Offset(cx, cy),
                            end = Offset(cx, h * 0.92f),
                            strokeWidth = w * 0.14f
                        )
                        drawLine(
                            color = Color(0xFFFFF5FA),
                            start = Offset(cx, cy),
                            end = Offset(cx, h * 0.90f),
                            strokeWidth = w * 0.08f
                        )
                    }
                    drawCircle(color = col, radius = minOf(w, h) * 0.34f, center = Offset(cx, cy * 0.92f))
                    drawCircle(color = Color(0xFF1F071A), radius = minOf(w, h) * 0.34f, center = Offset(cx, cy * 0.92f), style = Stroke(width = 4f))
                }

                name.startsWith("egg") -> {
                    val path = Path().apply {
                        moveTo(cx - w * 0.18f, h * 0.18f)
                        lineTo(cx + w * 0.18f, h * 0.18f)
                        lineTo(cx + w * 0.30f, h * 0.42f)
                        lineTo(cx + w * 0.20f, h * 0.88f)
                        lineTo(cx - w * 0.20f, h * 0.88f)
                        lineTo(cx - w * 0.30f, h * 0.42f)
                        close()
                    }
                    drawPath(path, color = Color(0xFFFF4DA6))
                    drawPath(path, color = Color(0xFF210819), style = Stroke(width = 5f))
                }

                name.startsWith("bat") -> {
                    val flap = if (name.endsWith("1")) -h * 0.08f else h * 0.08f
                    drawOval(color = Color(0xFF260D24), topLeft = Offset(cx - w * 0.42f, cy - h * 0.10f + flap), size = Size(w * 0.36f, h * 0.22f))
                    drawOval(color = Color(0xFF260D24), topLeft = Offset(cx + w * 0.06f, cy - h * 0.10f + flap), size = Size(w * 0.36f, h * 0.22f))
                    drawCircle(color = Color(0xFF2C122B), radius = minOf(w, h) * 0.22f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFFF5CAD), radius = w * 0.04f, center = Offset(cx - w * 0.07f, cy))
                    drawCircle(color = Color(0xFFFF5CAD), radius = w * 0.04f, center = Offset(cx + w * 0.07f, cy))
                }

                name.startsWith("icon_") -> {
                    val tint = Color(0xFF280820)
                    drawCircle(color = Color(0xFFFFF0F7), radius = minOf(w, h) * 0.4f, center = Offset(cx, cy))
                    drawCircle(color = tint, radius = minOf(w, h) * 0.4f, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                    drawCircle(color = if (name == "icon_alert") Color(0xFFEF4444) else Color(0xFFFF2A8E), radius = minOf(w, h) * 0.16f, center = Offset(cx, cy))
                }

                else -> {
                    drawCircle(color = Color(0xFF210B21), radius = w * 0.28f, center = Offset(cx - w * 0.16f, cy - h * 0.06f))
                    drawCircle(color = Color(0xFF210B21), radius = w * 0.28f, center = Offset(cx + w * 0.16f, cy - h * 0.06f))
                    drawOval(color = Color(0xFFFF5CAD), topLeft = Offset(cx - w * 0.22f, cy + h * 0.08f), size = Size(w * 0.44f, h * 0.36f))
                    drawCircle(color = Color(0xFFFDE2F0), radius = minOf(w, h) * 0.24f, center = Offset(cx, cy - h * 0.08f))
                    drawCircle(color = Color(0xFF210B21), radius = minOf(w, h) * 0.24f, center = Offset(cx, cy - h * 0.08f), style = Stroke(width = 4f))
                    drawCircle(color = Color(0xFFFF2A8E), radius = w * 0.045f, center = Offset(cx - w * 0.08f, cy - h * 0.07f))
                    drawCircle(color = Color(0xFFFF2A8E), radius = w * 0.045f, center = Offset(cx + w * 0.08f, cy - h * 0.07f))
                }
            }
        }
    }
}
