package com.shipmaster.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val ShipMasterEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Adds subtle tactile press-down scaling without interfering with ripple or accessibility.
 */
fun Modifier.bounceClick(
  targetScale: Float = 0.93f,
  enabled: Boolean = true,
  onClick: () -> Unit,
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) targetScale else 1f,
    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
    label = "bounceScale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = onClick,
    )
}

/**
 * Calm pulsing live indicator dot used while a focus timer is running.
 */
@Composable
fun PulsingLiveDot(
  color: Color,
  size: Dp = 8.dp,
  modifier: Modifier = Modifier,
) {
  val isPreview = LocalInspectionMode.current
  val scale: Float
  val alpha: Float
  if (isPreview) {
    scale = 1f
    alpha = 1f
  } else {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val animScale by transition.animateFloat(
      initialValue = 0.86f,
      targetValue = 1.22f,
      animationSpec = infiniteRepeatable(tween(950, easing = ShipMasterEaseOut), RepeatMode.Reverse),
      label = "liveDotScale",
    )
    val animAlpha by transition.animateFloat(
      initialValue = 0.5f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
      label = "liveDotAlpha",
    )
    scale = animScale
    alpha = animAlpha
  }
  Box(
    modifier = modifier
      .size(size)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
      }
      .clip(CircleShape)
      .background(color),
  )
}

/**
 * Smooth animated capsule progress bar; renders immediately at target value in Compose Previews.
 */
@Composable
fun AnimatedCapsuleProgressBar(
  progress: Float,
  fillColor: Color,
  trackColor: Color,
  minVisibleFraction: Float = 0.03f,
  modifier: Modifier = Modifier,
) {
  val isPreview = LocalInspectionMode.current
  val clamped = progress.coerceIn(0f, 1f)
  val animated by animateFloatAsState(
    targetValue = if (clamped > 0f) clamped.coerceAtLeast(minVisibleFraction) else 0f,
    animationSpec = tween(durationMillis = if (isPreview) 0 else 460, easing = ShipMasterEaseOut),
    label = "progressBar",
  )
  val shown = if (isPreview) (if (clamped > 0f) clamped.coerceAtLeast(minVisibleFraction) else 0f) else animated

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(100.dp))
      .background(trackColor),
  ) {
    if (shown > 0.001f) {
      Box(
        modifier = Modifier
          .fillMaxWidth(shown)
          .fillMaxHeight()
          .clip(RoundedCornerShape(100.dp))
          .background(fillColor),
      )
    }
  }
}
