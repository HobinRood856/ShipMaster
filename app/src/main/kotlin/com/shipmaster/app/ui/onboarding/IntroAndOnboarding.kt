package com.shipmaster.app.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shipmaster.app.R
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.LoraFontFamily
import com.shipmaster.app.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Short, weighted monochrome intro animation (~1.65s, tap anywhere to skip).
 * The ship wheel turns like gripping a helm before revealing the app name and tagline.
 */
@Composable
fun ShipMasterIntroScreen(
  isFirstRun: Boolean,
  language: AppLanguage,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val wheelAlpha = remember { Animatable(0f) }
  val wheelScale = remember { Animatable(0.76f) }
  val wheelRotation = remember { Animatable(-62f) }
  val titleAlpha = remember { Animatable(0f) }
  val titleOffsetY = remember { Animatable(18f) }
  val taglineAlpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    // 1. Bring the wheel in smoothly and turn it with a calm steering settle
    val wheelFadeJob = launch {
      wheelAlpha.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
    }
    val wheelScaleJob = launch {
      wheelScale.animateTo(1f, animationSpec = tween(680, easing = CubicBezierEasing(0.18f, 0.88f, 0.25f, 1f)))
    }
    val wheelTurnJob = launch {
      wheelRotation.animateTo(10f, animationSpec = tween(720, easing = CubicBezierEasing(0.22f, 0.90f, 0.30f, 1f)))
      wheelRotation.animateTo(0f, animationSpec = tween(320, easing = FastOutSlowInEasing))
    }

    // 2. Reveal brand name + tagline staggered neatly during the settle
    launch {
      delay(280L)
      launch { titleAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing)) }
      titleOffsetY.animateTo(0f, animationSpec = tween(460, easing = CubicBezierEasing(0.20f, 0.85f, 0.32f, 1f)))
    }
    launch {
      delay(500L)
      taglineAlpha.animateTo(1f, animationSpec = tween(440, easing = FastOutSlowInEasing))
    }

    wheelFadeJob.join()
    wheelScaleJob.join()
    wheelTurnJob.join()
    delay(620L)
    onFinished()
  }

  val isPersian = language == AppLanguage.PERSIAN
  val interaction = remember { MutableInteractionSource() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(palette.background)
      .clickable(interactionSource = interaction, indication = null, onClick = onFinished),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_shipmaster_mark),
        contentDescription = "ShipMaster logo",
        colorFilter = ColorFilter.tint(palette.textPrimary),
        modifier = Modifier
          .size(124.dp)
          .graphicsLayer {
            alpha = wheelAlpha.value
            scaleX = wheelScale.value
            scaleY = wheelScale.value
            rotationZ = wheelRotation.value
          },
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isFirstRun) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer {
              alpha = titleAlpha.value
              translationY = titleOffsetY.value
            },
          ) {
            Text(
              text = "ShipMaster",
              fontFamily = LoraFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 30.sp,
              color = palette.textPrimary,
            )
            Text(
              text = "·",
              fontSize = 24.sp,
              color = palette.textMuted,
            )
            Text(
              text = "ناخدا",
              fontFamily = VazirmatnFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 28.sp,
              color = palette.textPrimary,
            )
          }
          Text(
            text = "Take the helm of your life!",
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value },
          )
        } else {
          Text(
            text = if (isPersian) "ناخدا" else "ShipMaster",
            fontFamily = if (isPersian) VazirmatnFontFamily else LoraFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            color = palette.textPrimary,
            modifier = Modifier.graphicsLayer {
              alpha = titleAlpha.value
              translationY = titleOffsetY.value
            },
          )
          Text(
            text = if (isPersian) "سکان زندگیتو به دست بگیر!" else "Take the helm of your life!",
            fontFamily = if (isPersian) VazirmatnFontFamily else LoraFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value },
          )
        }
      }
    }
  }
}

/**
 * Clean bilingual first-run language picker so international users on any platform
 * can select English or Persian before entering the app.
 */
@Composable
fun LanguageOnboardingScreen(
  initialLanguage: AppLanguage,
  onConfirmLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  var selected by remember { mutableStateOf(initialLanguage) }

  // Force LTR container so English & Persian choices sit cleanly side-neutral
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(palette.background)
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(top = 24.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_shipmaster_mark),
          contentDescription = "ShipMaster",
          colorFilter = ColorFilter.tint(palette.textPrimary),
          modifier = Modifier.size(64.dp),
        )
        Text(
          text = "Choose your language",
          fontFamily = LoraFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 24.sp,
          color = palette.textPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "زبان برنامه را انتخاب کنید",
          fontFamily = VazirmatnFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 16.sp,
          color = palette.textSecondary,
          textAlign = TextAlign.Center,
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        LanguageChoiceCard(
          title = "English",
          brandLine = "ShipMaster",
          tagline = "Take the helm of your life!",
          selected = selected == AppLanguage.ENGLISH,
          isRtl = false,
          onClick = { selected = AppLanguage.ENGLISH },
        )
        LanguageChoiceCard(
          title = "فارسی",
          brandLine = "ناخدا",
          tagline = "سکان زندگیتو به دست بگیر!",
          selected = selected == AppLanguage.PERSIAN,
          isRtl = true,
          onClick = { selected = AppLanguage.PERSIAN },
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Button(
          onClick = { onConfirmLanguage(selected) },
          shape = RoundedCornerShape(100.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.monoPrimary,
            contentColor = palette.onMonoPrimary,
          ),
          modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
          Text(
            text = if (selected == AppLanguage.PERSIAN) "شروع · ادامه" else "Continue",
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          )
        }
        Text(
          text = "by Hobin Rood",
          fontFamily = LoraFontFamily,
          fontSize = 12.sp,
          color = palette.textMuted,
        )
        Spacer(modifier = Modifier.height(2.dp))
      }
    }
  }
}

@Composable
private fun LanguageChoiceCard(
  title: String,
  brandLine: String,
  tagline: String,
  selected: Boolean,
  isRtl: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = if (selected) palette.surface else palette.surfaceSubtle.copy(alpha = 0.72f),
      border = BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) palette.monoPrimary else palette.border,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onClick),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = title,
            fontFamily = if (isRtl) VazirmatnFontFamily else LoraFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = palette.textPrimary,
          )
          Text(
            text = "$brandLine · $tagline",
            fontFamily = VazirmatnFontFamily,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (selected) palette.monoPrimary else palette.cellEmpty),
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              tint = palette.onMonoPrimary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}
