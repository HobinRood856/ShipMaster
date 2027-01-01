package com.shipmaster.app.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.LocalThemeStyle
import kotlin.math.cos
import kotlin.math.sin

/**
 * Serene, slowly drifting liquid aura mesh behind the entire app when Liquid Glass is enabled.
 * Uses hardware RenderEffect blur on Android 12+ and silky multi-stop radial gradients on older APIs.
 */
@Composable
fun LiquidGlassBackdrop(
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val isPreview = LocalInspectionMode.current
  val phase: Float
  if (isPreview) {
    phase = 0.35f
  } else {
    val transition = rememberInfiniteTransition(label = "liquidBackdrop")
    val animPhase by transition.animateFloat(
      initialValue = 0f,
      targetValue = (Math.PI * 2.0).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 22_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "orbPhase",
    )
    phase = animPhase
  }

  val baseColor = if (isDark) Color(0xFF060911) else Color(0xFFE7EEF6)
  val orb1Color = if (isDark) Color(0xFF28559A) else Color(0xFF8DBBF8)
  val orb2Color = if (isDark) Color(0xFF4C3384) else Color(0xFFC2AEF6)
  val orb3Color = if (isDark) Color(0xFF17606D) else Color(0xFF8ED7DE)
  val orb4Color = if (isDark) Color(0xFF314461) else Color(0xFFFFFFFF)

  val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    Modifier.blur(48.dp)
  } else {
    Modifier
  }

  Box(modifier = modifier.fillMaxSize().background(baseColor)) {
    Canvas(modifier = Modifier.fillMaxSize().then(blurModifier)) {
      val w = size.width
      val h = size.height
      val maxDim = maxOf(w, h)

      // Top-right cool sapphire orb
      val c1 = Offset(
        x = w * (0.80f + 0.10f * sin(phase)),
        y = h * (0.14f + 0.06f * cos(phase)),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(orb1Color.copy(alpha = if (isDark) 0.56f else 0.62f), Color.Transparent),
          center = c1,
          radius = maxDim * 0.54f,
        ),
        radius = maxDim * 0.54f,
        center = c1,
      )

      // Mid-left violet-mist orb
      val c2 = Offset(
        x = w * (0.16f + 0.08f * cos(phase + 1.2f)),
        y = h * (0.46f + 0.08f * sin(phase + 0.8f)),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(orb2Color.copy(alpha = if (isDark) 0.44f else 0.52f), Color.Transparent),
          center = c2,
          radius = maxDim * 0.50f,
        ),
        radius = maxDim * 0.50f,
        center = c2,
      )

      // Bottom sea-glass orb (refracts beautifully behind floating glass dock!)
      val c3 = Offset(
        x = w * (0.72f + 0.12f * cos(phase + 2.4f)),
        y = h * (0.86f + 0.05f * sin(phase + 2.0f)),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(orb3Color.copy(alpha = if (isDark) 0.46f else 0.56f), Color.Transparent),
          center = c3,
          radius = maxDim * 0.48f,
        ),
        radius = maxDim * 0.48f,
        center = c3,
      )

      // Upper-left pearlescent highlight orb
      val c4 = Offset(
        x = w * (0.24f + 0.07f * sin(phase + 3.1f)),
        y = h * (0.08f + 0.04f * cos(phase + 1.7f)),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(orb4Color.copy(alpha = if (isDark) 0.24f else 0.86f), Color.Transparent),
          center = c4,
          radius = maxDim * 0.42f,
        ),
        radius = maxDim * 0.42f,
        center = c4,
      )
    }

    // Gentle top specular vignette keeping headers & status bar crisp
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = if (isDark) {
              listOf(Color(0x3805070E), Color.Transparent, Color(0x4205070E))
            } else {
              listOf(Color(0x40FFFFFF), Color.Transparent, Color(0x28D4E0EE))
            },
          ),
        ),
    )
  }
}

/**
 * Applies authentic iOS 26-inspired Liquid Glass sheen, diagonal specular rim,
 * and subtle top-edge refraction glint when [ThemeStyle.LIQUID_GLASS] is active.
 */
fun Modifier.liquidGlassChrome(
  cornerRadius: Dp = 24.dp,
  isDark: Boolean,
  tintColor: Color? = null,
  emphasized: Boolean = false,
  dockBacking: Boolean = false,
  elevation: Dp = 0.dp,
): Modifier = composed {
  val shape = RoundedCornerShape(cornerRadius)
  val shadowMod = if (elevation > 0.dp) {
    Modifier.shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = if (isDark) Color(0x99000000) else Color(0x331B2A4A),
      spotColor = if (isDark) Color(0xB3000000) else Color(0x3D1B2A4A),
    )
  } else Modifier

  val backingMod = if (dockBacking) {
    Modifier.background(
      color = if (isDark) Color(0xCC0D1322) else Color(0xD8F2F6FC),
      shape = shape,
    )
  } else Modifier

  this
    .then(shadowMod)
    .clip(shape)
    .then(backingMod)
    .background(
      brush = if (isDark) {
        Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = if (emphasized) 0.17f else 0.12f),
            Color.White.copy(alpha = if (emphasized) 0.09f else 0.06f),
          ),
        )
      } else {
        Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = if (emphasized) 0.84f else 0.72f),
            Color.White.copy(alpha = if (emphasized) 0.62f else 0.48f),
          ),
        )
      },
      shape = shape,
    )
    .then(
      if (tintColor != null) {
        Modifier.background(tintColor.copy(alpha = if (isDark) 0.16f else 0.10f), shape)
      } else Modifier,
    )
    .drawWithContent {
      drawContent()
      val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
      val strokePx = (if (emphasized) 1.35.dp else 1.dp).toPx()
      val inset = strokePx / 2f

      // Diagonal specular glass rim
      val rimBrush = Brush.linearGradient(
        colors = if (isDark) {
          listOf(
            Color.White.copy(alpha = if (emphasized) 0.56f else 0.40f),
            Color.White.copy(alpha = 0.09f),
            Color.White.copy(alpha = if (emphasized) 0.28f else 0.18f),
          )
        } else {
          listOf(
            Color.White.copy(alpha = 0.98f),
            Color(0xFFB8C7DC).copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.86f),
          )
        },
        start = Offset.Zero,
        end = Offset(size.width, size.height),
      )
      drawRoundRect(
        brush = rimBrush,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(rPx, rPx),
        style = Stroke(width = strokePx),
      )

      // Subtle inner top-edge reflection glint
      val glintHeight = minOf(size.height * 0.26f, 22.dp.toPx())
      if (glintHeight > 4f) {
        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              Color.White.copy(alpha = if (isDark) 0.12f else 0.38f),
              Color.Transparent,
            ),
            startY = inset,
            endY = glintHeight,
          ),
          topLeft = Offset(inset, inset),
          size = Size(size.width - strokePx, glintHeight),
          cornerRadius = CornerRadius(rPx, rPx),
        )
      }
    }
}

/**
 * Reusable container that renders crisp flat monochrome cards in [ThemeStyle.MINIMAL]
 * and luminous specular frosted cards in [ThemeStyle.LIQUID_GLASS].
 */
@Composable
fun GlassAwareCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  tintColor: Color? = null,
  emphasized: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val shape = RoundedCornerShape(cornerRadius)
  val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

  if (isGlass) {
    Box(
      modifier = modifier
        .liquidGlassChrome(
          cornerRadius = cornerRadius,
          isDark = palette.isDark,
          tintColor = tintColor,
          emphasized = emphasized,
          elevation = if (palette.isDark) 0.dp else 6.dp,
        )
        .then(clickMod),
    ) {
      content()
    }
  } else {
    Surface(
      shape = shape,
      color = palette.surface,
      border = BorderStroke(1.dp, if (emphasized) palette.borderStrong else palette.border),
      modifier = modifier.clip(shape).then(clickMod),
    ) {
      content()
    }
  }
}

/**
 * Live mini-preview selector card used in Settings to pick between Minimal and Liquid Glass.
 */
@Composable
fun ThemeStyleCard(
  title: String,
  subtitle: String,
  previewGlass: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isDark = palette.isDark

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = if (selected) palette.monoSoft else palette.surfaceSubtle,
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.monoPrimary else palette.border),
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .bounceClick(targetScale = 0.96f, onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Live mini preview canvas
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(68.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            if (previewGlass) {
              if (isDark) Color(0xFF0A1020) else Color(0xFFE3ECF8)
            } else {
              if (isDark) Color(0xFF000000) else Color(0xFFF3F3F5)
            },
          ),
      ) {
        if (previewGlass) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(if (isDark) Color(0x99356AC3) else Color(0xBB89B9FA), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.28f),
                radius = size.width * 0.55f,
              ),
              radius = size.width * 0.55f,
              center = Offset(size.width * 0.22f, size.height * 0.28f),
            )
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(if (isDark) Color(0x886A44B8) else Color(0xBBC7B0F7), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.82f),
                radius = size.width * 0.50f,
              ),
              radius = size.width * 0.50f,
              center = Offset(size.width * 0.85f, size.height * 0.82f),
            )
          }
          Box(
            modifier = Modifier
              .align(Alignment.Center)
              .padding(horizontal = 10.dp)
              .fillMaxWidth()
              .height(34.dp)
              .liquidGlassChrome(cornerRadius = 11.dp, isDark = isDark, emphasized = true),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF3B82F6)))
              Box(modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(100.dp)).background(if (isDark) Color.White.copy(0.65f) else Color(0xFF1E293B).copy(0.5f)))
            }
          }
        } else {
          Surface(
            shape = RoundedCornerShape(11.dp),
            color = if (isDark) Color(0xFF141416) else Color(0xFFFFFFFF),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF2B2B31) else Color(0xFFE0E0E6)),
            modifier = Modifier
              .align(Alignment.Center)
              .padding(horizontal = 10.dp)
              .fillMaxWidth()
              .height(34.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF3B82F6)))
              Box(modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(100.dp)).background(if (isDark) Color.White.copy(0.65f) else Color(0xFF09090B).copy(0.6f)))
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
          )
        }
        if (selected) {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(palette.monoPrimary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              tint = palette.onMonoPrimary,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    }
  }
}
