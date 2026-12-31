package com.shipmaster.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.shipmaster.app.R
import com.shipmaster.app.ui.ShipMasterTab
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.i18n.ShipMasterStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Identifiers for real on-screen UI controls spotlighted during the interactive tutorial.
 */
enum class CoachMarkTarget {
  PLANNER_ADD,
  PLANNER_MODE,
  NAV_TIMER,
  TASKS_SEGMENT,
  HABITS_ADD,
  REPORTS_TABS,
}

data class CoachMarkTargetInfo(
  val rectInRoot: Rect,
  val cornerRadius: Dp,
)

@Stable
class CoachMarkController {
  private val targets = mutableStateMapOf<CoachMarkTarget, CoachMarkTargetInfo>()

  fun update(target: CoachMarkTarget, rectInRoot: Rect, cornerRadius: Dp) {
    if (rectInRoot.width > 0f && rectInRoot.height > 0f) {
      targets[target] = CoachMarkTargetInfo(rectInRoot, cornerRadius)
    }
  }

  fun clear(target: CoachMarkTarget) {
    targets.remove(target)
  }

  fun get(target: CoachMarkTarget?): CoachMarkTargetInfo? = target?.let { targets[it] }
}

val LocalCoachMarkController = compositionLocalOf<CoachMarkController?> { null }

/**
 * Registers a composable's root bounds so the interactive spotlight tutorial can highlight it.
 * Adds near-zero overhead when no tutorial is active.
 */
fun Modifier.coachMarkTarget(
  target: CoachMarkTarget,
  cornerRadius: Dp = 18.dp,
): Modifier = composed {
  val controller = LocalCoachMarkController.current ?: return@composed this
  DisposableEffect(controller, target) {
    onDispose { controller.clear(target) }
  }
  this.onGloballyPositioned { coords ->
    if (coords.isAttached) {
      val pos = coords.positionInRoot()
      val size = coords.size.toSize()
      controller.update(target, Rect(pos, size), cornerRadius)
    }
  }
}

data class CoachMarkStep(
  val tab: ShipMasterTab,
  val target: CoachMarkTarget?,
  val icon: ImageVector?,
  val title: String,
  val body: String,
)

fun buildTutorialSteps(strings: ShipMasterStrings): List<CoachMarkStep> = listOf(
  CoachMarkStep(
    tab = ShipMasterTab.PLANNER,
    target = null,
    icon = null,
    title = strings.tutorialWelcomeTitle,
    body = strings.tutorialWelcomeBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.PLANNER,
    target = CoachMarkTarget.PLANNER_ADD,
    icon = Icons.Outlined.AddCircleOutline,
    title = strings.tutorialPlanAddTitle,
    body = strings.tutorialPlanAddBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.PLANNER,
    target = CoachMarkTarget.PLANNER_MODE,
    icon = Icons.AutoMirrored.Outlined.CompareArrows,
    title = strings.tutorialCompareTitle,
    body = strings.tutorialCompareBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.TIMER,
    target = CoachMarkTarget.NAV_TIMER,
    icon = Icons.Outlined.Timer,
    title = strings.tutorialTimerTitle,
    body = strings.tutorialTimerBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.TASKS,
    target = CoachMarkTarget.TASKS_SEGMENT,
    icon = Icons.Outlined.CheckCircle,
    title = strings.tutorialTasksTitle,
    body = strings.tutorialTasksBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.HABITS,
    target = CoachMarkTarget.HABITS_ADD,
    icon = Icons.Outlined.Loop,
    title = strings.tutorialHabitsTitle,
    body = strings.tutorialHabitsBody,
  ),
  CoachMarkStep(
    tab = ShipMasterTab.REPORTS,
    target = CoachMarkTarget.REPORTS_TABS,
    icon = Icons.Outlined.BarChart,
    title = strings.tutorialReportsTitle,
    body = strings.tutorialReportsBody,
  ),
)

/**
 * Minimal, monochrome One UI interactive spotlight coach-mark tutorial overlay.
 * Cuts a crisp glowing window around real controls, smoothly morphs across tabs,
 * and positions an elevated floating guide card with a dynamic pointer arrow.
 */
@Composable
fun ShipMasterTutorialOverlay(
  steps: List<CoachMarkStep>,
  stepIndex: Int,
  controller: CoachMarkController,
  onNext: () -> Unit,
  onBack: () -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val density = LocalDensity.current

  val safeIndex = stepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
  val step = steps.getOrNull(safeIndex) ?: return
  val isFirst = safeIndex == 0
  val isLast = safeIndex == steps.lastIndex

  BackHandler {
    if (isFirst) onSkip() else onBack()
  }

  var overlayOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
  var cardSizePx by remember { mutableStateOf(IntSize.Zero) }

  // Resolve target relative to the overlay box (handles edge-to-edge & insets seamlessly)
  val rawInfo = controller.get(step.target)
  val localTargetRect = rawInfo?.rectInRoot?.let { r ->
    Rect(
      left = r.left - overlayOffsetInRoot.x,
      top = r.top - overlayOffsetInRoot.y,
      right = r.right - overlayOffsetInRoot.x,
      bottom = r.bottom - overlayOffsetInRoot.y,
    )
  }

  // Keep last valid rect across 1-frame tab transitions so spotlight never jumps to (0,0)
  var lastValidRect by remember { mutableStateOf<Rect?>(null) }
  var lastValidCornerDp by remember { mutableStateOf(18.dp) }
  LaunchedEffect(localTargetRect, rawInfo?.cornerRadius) {
    if (localTargetRect != null) {
      lastValidRect = localTargetRect
      lastValidCornerDp = rawInfo.cornerRadius
    }
  }

  val hasCutoutTarget = step.target != null && (localTargetRect != null || lastValidRect != null)
  val padPx = with(density) { 6.dp.toPx() }
  val desiredRect = if (hasCutoutTarget) {
    val base = localTargetRect ?: lastValidRect!!
    Rect(
      left = base.left - padPx,
      top = base.top - padPx,
      right = base.right + padPx,
      bottom = base.bottom + padPx,
    )
  } else {
    Rect.Zero
  }

  // Seed instantly when moving from welcome step (no cutout) to step 1 (first cutout)
  var prevHadCutout by remember { mutableStateOf(false) }
  val morphEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
  val animatedRect by animateRectAsState(
    targetValue = if (hasCutoutTarget) desiredRect else (lastValidRect ?: Rect.Zero),
    animationSpec = tween(
      durationMillis = if (!prevHadCutout && hasCutoutTarget) 0 else 420,
      easing = morphEasing,
    ),
    label = "spotlightRect",
  )
  LaunchedEffect(hasCutoutTarget) { prevHadCutout = hasCutoutTarget }

  val cutoutAlpha by animateFloatAsState(
    targetValue = if (step.target != null && localTargetRect != null) 1f else 0f,
    animationSpec = tween(260, easing = FastOutSlowInEasing),
    label = "cutoutAlpha",
  )

  val cornerRadiusDp by animateDpAsState(
    targetValue = lastValidCornerDp + 4.dp,
    animationSpec = tween(320, easing = FastOutSlowInEasing),
    label = "cutoutCorner",
  )

  // Gentle breathing pulse for the spotlight halo ring
  val pulseTransition = rememberInfiniteTransition(label = "spotlightPulse")
  val pulseSpreadDp by pulseTransition.animateFloat(
    initialValue = 2f,
    targetValue = 7.5f,
    animationSpec = infiniteRepeatable(
      animation = tween(1350, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseSpread",
  )
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = 0.42f,
    targetValue = 0.12f,
    animationSpec = infiniteRepeatable(
      animation = tween(1350, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  val scrimColor = if (palette.isDark) Color(0xCC000000) else Color(0xB309090B)
  val ringColor = Color.White
  val cardBorderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

  val safeTopPx = WindowInsets.safeDrawing.getTop(density).toFloat() + with(density) { 12.dp.toPx() }
  val safeBottomPadding = WindowInsets.safeDrawing.getBottom(density).toFloat() + with(density) { 16.dp.toPx() }
  val sideMarginPx = with(density) { 18.dp.toPx() }
  val arrowHeightPx = with(density) { 9.dp.toPx() }
  val arrowHalfWidthPx = with(density) { 10.dp.toPx() }
  val arrowGapPx = with(density) { 12.dp.toPx() }
  val cornerClampPx = with(density) { 28.dp.toPx() }

  val scrimInteraction = remember { MutableInteractionSource() }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .onGloballyPositioned { coords ->
        if (coords.isAttached) {
          overlayOffsetInRoot = coords.positionInRoot()
        }
      }
      .clickable(
        interactionSource = scrimInteraction,
        indication = null,
        onClick = {
          // Swallow taps on scrim; advance smoothly only via cutout or card controls
        },
      ),
  ) {
    val screenW = constraints.maxWidth.toFloat()
    val screenH = constraints.maxHeight.toFloat()
    val safeBottomPx = screenH - safeBottomPadding

    // 1. Dark dim scrim with crisp offscreen rounded-rect cutout + pulsing halo ring
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
      drawRect(color = scrimColor)

      if (cutoutAlpha > 0.01f && animatedRect.width > 1f && animatedRect.height > 1f) {
        val maxR = min(animatedRect.width, animatedRect.height) / 2f
        val rPx = with(density) { cornerRadiusDp.toPx() }.coerceAtMost(maxR)

        drawRoundRect(
          color = Color.Transparent,
          topLeft = animatedRect.topLeft,
          size = animatedRect.size,
          cornerRadius = CornerRadius(rPx, rPx),
          blendMode = BlendMode.Clear,
        )

        // Outer breathing halo ring
        val spreadPx = with(density) { pulseSpreadDp.dp.toPx() }
        val outerR = (rPx + spreadPx).coerceAtMost(maxR + spreadPx)
        drawRoundRect(
          color = ringColor.copy(alpha = pulseAlpha * cutoutAlpha),
          topLeft = Offset(animatedRect.left - spreadPx, animatedRect.top - spreadPx),
          size = Size(animatedRect.width + spreadPx * 2f, animatedRect.height + spreadPx * 2f),
          cornerRadius = CornerRadius(outerR, outerR),
          style = Stroke(width = with(density) { 1.4.dp.toPx() }),
        )

        // Crisp inner highlight frame
        drawRoundRect(
          color = ringColor.copy(alpha = 0.88f * cutoutAlpha),
          topLeft = animatedRect.topLeft,
          size = animatedRect.size,
          cornerRadius = CornerRadius(rPx, rPx),
          style = Stroke(width = with(density) { 1.5.dp.toPx() }),
        )
      }
    }

    // Invisible tap target directly over the spotlighted control to advance naturally
    if (step.target != null && localTargetRect != null && cutoutAlpha > 0.6f) {
      Box(
        modifier = Modifier
          .offset {
            IntOffset(animatedRect.left.roundToInt(), animatedRect.top.roundToInt())
          }
          .size(
            width = with(density) { animatedRect.width.toDp() },
            height = with(density) { animatedRect.height.toDp() },
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onNext,
          ),
      )
    }

    // 2. Centered Welcome Card OR Anchored Spotlight Coach-Mark Card
    if (step.target == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
      ) {
        WelcomeTutorialCard(
          step = step,
          totalSteps = steps.size,
          stepIndex = safeIndex,
          borderColor = cardBorderColor,
          onStart = onNext,
          onSkip = onSkip,
        )
      }
    } else {
      val maxCardWidthPx = min(screenW - sideMarginPx * 2f, with(density) { 380.dp.toPx() })
      val cardLeftPx = ((screenW - maxCardWidthPx) / 2f).coerceAtLeast(sideMarginPx)
      val effectiveTarget = localTargetRect?.let {
        Rect(it.left - padPx, it.top - padPx, it.right + padPx, it.bottom + padPx)
      } ?: animatedRect

      val spaceAbove = effectiveTarget.top - safeTopPx
      val spaceBelow = safeBottomPx - effectiveTarget.bottom
      val estimatedCardH = if (cardSizePx.height > 0) cardSizePx.height.toFloat() else with(density) { 196.dp.toPx() }
      val showBelow = spaceBelow >= estimatedCardH + arrowGapPx || spaceBelow >= spaceAbove

      val desiredCardTopPx = if (showBelow) {
        (effectiveTarget.bottom + arrowGapPx).coerceIn(safeTopPx, (safeBottomPx - estimatedCardH).coerceAtLeast(safeTopPx))
      } else {
        (effectiveTarget.top - arrowGapPx - estimatedCardH).coerceIn(safeTopPx, (safeBottomPx - estimatedCardH).coerceAtLeast(safeTopPx))
      }

      val animatedCardTopPx by animateFloatAsState(
        targetValue = desiredCardTopPx,
        animationSpec = tween(340, easing = morphEasing),
        label = "cardTop",
      )

      // Physical X coordinate for pointer triangle tip (clamped safely inside rounded corners)
      val arrowCenterX = effectiveTarget.center.x.coerceIn(
        cardLeftPx + cornerClampPx,
        cardLeftPx + maxCardWidthPx - cornerClampPx,
      )

      // Floating Coach-Mark Card
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, cardBorderColor),
        shadowElevation = 18.dp,
        modifier = Modifier
          .offset { IntOffset(cardLeftPx.roundToInt(), animatedCardTopPx.roundToInt()) }
          .width(with(density) { maxCardWidthPx.toDp() })
          .onSizeChanged { cardSizePx = it },
      ) {
        AnimatedContent(
          targetState = safeIndex,
          transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f)) togetherWith fadeOut(tween(150))
          },
          label = "coachCardBody",
        ) { idx ->
          val current = steps[idx]
          val last = idx == steps.lastIndex
          Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              current.icon?.let { icon ->
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.monoSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                  text = current.title,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = palette.textPrimary,
                )
                Text(
                  text = if (strings.isPersian) {
                    "${strings.formatInt(idx + 1)} از ${strings.formatInt(steps.size)}"
                  } else {
                    "${idx + 1} of ${steps.size}"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
              TextButton(
                onClick = onSkip,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              ) {
                Text(
                  text = strings.tutorialSkip,
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.textMuted,
                )
              }
            }

            Text(
              text = current.body,
              style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
              color = palette.textSecondary,
            )

            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              TutorialProgressDots(
                count = steps.size,
                activeIndex = idx,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = CircleShape,
                  color = palette.surfaceSubtle,
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                      contentDescription = strings.tutorialBack,
                      tint = palette.textPrimary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Button(
                  onClick = onNext,
                  shape = RoundedCornerShape(100.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = palette.monoPrimary,
                    contentColor = palette.onMonoPrimary,
                  ),
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                  modifier = Modifier.height(38.dp),
                ) {
                  Text(
                    text = if (last) strings.tutorialFinish else strings.tutorialNext,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  )
                  if (!last) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Seamless pointer arrow drawn after the card so it cleanly masks the card border seam
      if (cutoutAlpha > 0.25f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cardH = if (cardSizePx.height > 0) cardSizePx.height.toFloat() else estimatedCardH
          val overlapPx = with(density) { 2.dp.toPx() }
          val arrowPath = Path()
          val edgePath = Path()
          if (showBelow) {
            val baseY = animatedCardTopPx + overlapPx
            val edgeY = animatedCardTopPx + with(density) { 0.5.dp.toPx() }
            val tipY = (animatedCardTopPx - arrowHeightPx).coerceAtLeast(animatedRect.bottom + 3f)
            arrowPath.moveTo(arrowCenterX - arrowHalfWidthPx, baseY)
            arrowPath.lineTo(arrowCenterX, tipY)
            arrowPath.lineTo(arrowCenterX + arrowHalfWidthPx, baseY)
            arrowPath.close()
            edgePath.moveTo(arrowCenterX - arrowHalfWidthPx, edgeY)
            edgePath.lineTo(arrowCenterX, tipY)
            edgePath.lineTo(arrowCenterX + arrowHalfWidthPx, edgeY)
          } else {
            val baseY = animatedCardTopPx + cardH - overlapPx
            val edgeY = animatedCardTopPx + cardH - with(density) { 0.5.dp.toPx() }
            val tipY = (animatedCardTopPx + cardH + arrowHeightPx).coerceAtMost(animatedRect.top - 3f)
            arrowPath.moveTo(arrowCenterX - arrowHalfWidthPx, baseY)
            arrowPath.lineTo(arrowCenterX, tipY)
            arrowPath.lineTo(arrowCenterX + arrowHalfWidthPx, baseY)
            arrowPath.close()
            edgePath.moveTo(arrowCenterX - arrowHalfWidthPx, edgeY)
            edgePath.lineTo(arrowCenterX, tipY)
            edgePath.lineTo(arrowCenterX + arrowHalfWidthPx, edgeY)
          }
          drawPath(arrowPath, color = palette.surface.copy(alpha = cutoutAlpha))
          drawPath(
            edgePath,
            color = cardBorderColor.copy(alpha = cardBorderColor.alpha * cutoutAlpha),
            style = Stroke(width = with(density) { 1.dp.toPx() }),
          )
        }
      }
    }
  }
}

@Composable
private fun WelcomeTutorialCard(
  step: CoachMarkStep,
  totalSteps: Int,
  stepIndex: Int,
  borderColor: Color,
  onStart: () -> Unit,
  onSkip: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  val wheelAngle = remember { Animatable(-28f) }
  LaunchedEffect(Unit) {
    wheelAngle.animateTo(0f, animationSpec = tween(720, easing = CubicBezierEasing(0.18f, 0.9f, 0.28f, 1f)))
  }

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = 24.dp,
    modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(70.dp)
          .clip(RoundedCornerShape(22.dp))
          .background(palette.monoPrimary),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_shipmaster_mark),
          contentDescription = strings.appName,
          colorFilter = ColorFilter.tint(palette.onMonoPrimary),
          modifier = Modifier
            .size(44.dp)
            .graphicsLayer { rotationZ = wheelAngle.value },
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = step.title,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = palette.textPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = strings.appTagline,
          style = MaterialTheme.typography.labelLarge,
          color = palette.textMuted,
          textAlign = TextAlign.Center,
        )
      }

      Text(
        text = step.body,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
        color = palette.textSecondary,
        textAlign = TextAlign.Center,
      )

      // Subtle hint of subject color coding inside strictly monochrome chrome
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp),
      ) {
        listOf(
          Color(0xFF2563EB),
          Color(0xFF8B5CF6),
          Color(0xFFF97316),
          Color(0xFF16A34A),
        ).forEach { dotColor ->
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(dotColor),
          )
        }
      }

      TutorialProgressDots(count = totalSteps, activeIndex = stepIndex)

      Button(
        onClick = onStart,
        shape = RoundedCornerShape(100.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = palette.monoPrimary,
          contentColor = palette.onMonoPrimary,
        ),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Text(
          text = strings.tutorialStart,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }

      TextButton(
        onClick = onSkip,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      ) {
        Text(
          text = strings.tutorialSkip,
          style = MaterialTheme.typography.labelLarge,
          color = palette.textMuted,
        )
      }
    }
  }
}

@Composable
private fun TutorialProgressDots(
  count: Int,
  activeIndex: Int,
) {
  val palette = LocalShipMasterPalette.current
  Row(
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(count) { idx ->
      val active = idx == activeIndex
      val w by animateDpAsState(
        targetValue = if (active) 18.dp else 6.dp,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "dotWidth",
      )
      Box(
        modifier = Modifier
          .width(w)
          .height(6.dp)
          .clip(RoundedCornerShape(100.dp))
          .background(if (active) palette.monoPrimary else palette.borderStrong),
      )
    }
  }
}
