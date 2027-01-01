package com.shipmaster.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shipmaster.app.R
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.data.prefs.UserSettings
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.ui.components.GlassAwareCard
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.ThemeStyleCard
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette

@Composable
fun SettingsScreen(
  settings: UserSettings,
  onBack: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectThemeStyle: (ThemeStyle) -> Unit = {},
  onChangePlannerHours: (Int, Int) -> Unit,
  onToggleSyncTimerToActual: (Boolean) -> Unit,
  onToggleSyncHabitPlanToLog: (Boolean) -> Unit,
  onReplayTutorial: () -> Unit = {},
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val appVersion = remember(context) {
    try {
      context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    } catch (_: Throwable) {
      "1.0.0"
    }
  }

  fun openExternalUrl(url: String) {
    try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (_: Throwable) {
      // No browser/handler installed
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.close, tint = palette.textPrimary)
        }
        Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
      }
    }

    item(key = "appearance") {
      GlassAwareCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          MonochromePillSegmentBar(
            options = listOf("فارسی", "English"),
            selectedIndex = if (settings.language == AppLanguage.PERSIAN) 0 else 1,
            onSelect = { onSelectLanguage(if (it == 0) AppLanguage.PERSIAN else AppLanguage.ENGLISH) },
          )

          Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          MonochromePillSegmentBar(
            options = listOf(strings.themeSystem, strings.themeLight, strings.themeDark),
            selectedIndex = settings.themeMode.ordinal,
            onSelect = { onSelectThemeMode(ThemeMode.entries[it]) },
          )

          Text(strings.themeStyleLabel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeStyleCard(
              title = strings.themeStyleMinimal,
              subtitle = strings.themeStyleMinimalDesc,
              previewGlass = false,
              selected = settings.themeStyle == ThemeStyle.MINIMAL,
              onClick = { onSelectThemeStyle(ThemeStyle.MINIMAL) },
              modifier = Modifier.weight(1f),
            )
            ThemeStyleCard(
              title = strings.themeStyleLiquidGlass,
              subtitle = strings.themeStyleLiquidGlassDesc,
              previewGlass = true,
              selected = settings.themeStyle == ThemeStyle.LIQUID_GLASS,
              onClick = { onSelectThemeStyle(ThemeStyle.LIQUID_GLASS) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    item(key = "planner_hours") {
      GlassAwareCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(strings.plannerHoursLabel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HourStepper(
              label = strings.startTimeLabel,
              hour = settings.plannerDayStartHour,
              onDec = { onChangePlannerHours((settings.plannerDayStartHour - 1).coerceAtLeast(0), settings.plannerDayEndHour) },
              onInc = { onChangePlannerHours((settings.plannerDayStartHour + 1).coerceAtMost(settings.plannerDayEndHour - 6), settings.plannerDayEndHour) },
              modifier = Modifier.weight(1f),
            )
            HourStepper(
              label = strings.endTimeLabel,
              hour = settings.plannerDayEndHour,
              onDec = { onChangePlannerHours(settings.plannerDayStartHour, (settings.plannerDayEndHour - 1).coerceAtLeast(settings.plannerDayStartHour + 6)) },
              onInc = { onChangePlannerHours(settings.plannerDayStartHour, (settings.plannerDayEndHour + 1).coerceAtMost(24)) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    item(key = "sync") {
      GlassAwareCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(strings.syncSectionTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(strings.autoSyncTimerDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.autoSyncTimerToActual,
              onCheckedChange = onToggleSyncTimerToActual,
              colors = SwitchDefaults.colors(checkedThumbColor = palette.onMonoPrimary, checkedTrackColor = palette.monoPrimary),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(strings.autoSyncHabitDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.autoSyncHabitPlanToLog,
              onCheckedChange = onToggleSyncHabitPlanToLog,
              colors = SwitchDefaults.colors(checkedThumbColor = palette.onMonoPrimary, checkedTrackColor = palette.monoPrimary),
            )
          }
        }
      }
    }

    item(key = "widgets_guide") {
      GlassAwareCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(strings.widgetsGuideTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(strings.widgetsGuideBody, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
          }
          HorizontalDivider(color = palette.border)
          SocialLinkRow(
            icon = Icons.Outlined.Explore,
            title = strings.tutorialReplayTitle,
            subtitle = strings.tutorialReplayDesc,
            trailingIcon = Icons.Outlined.PlayArrow,
            onClick = onReplayTutorial,
          )
        }
      }
    }

    item(key = "about_contact") {
      GlassAwareCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.monoPrimary),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                painter = painterResource(id = R.drawable.ic_shipmaster_mark),
                contentDescription = strings.appName,
                colorFilter = ColorFilter.tint(palette.onMonoPrimary),
                modifier = Modifier.size(30.dp),
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(strings.appName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                Surface(
                  shape = RoundedCornerShape(100.dp),
                  color = palette.surfaceSubtle,
                ) {
                  Text(
                    text = "v$appVersion",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Text(strings.appTagline, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
          }

          HorizontalDivider(color = palette.border)

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(strings.aboutTitle, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Text(strings.madeByLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.textPrimary)

            SocialLinkRow(
              icon = Icons.AutoMirrored.Outlined.Send,
              title = strings.telegramLabel,
              subtitle = "@hobin_rood",
              onClick = { openExternalUrl("https://t.me/hobin_rood") },
            )
            SocialLinkRow(
              icon = Icons.Outlined.Code,
              title = strings.githubLabel,
              subtitle = "github.com/HobinRood856",
              onClick = { openExternalUrl("https://github.com/HobinRood856") },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SocialLinkRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.OpenInNew,
  onClick: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.surfaceSubtle,
    border = BorderStroke(1.dp, palette.border),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
      }
      Icon(trailingIcon, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
    }
  }
}

@Composable
private fun HourStepper(
  label: String,
  hour: Int,
  onDec: () -> Unit,
  onInc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.surfaceSubtle,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = palette.surface, modifier = Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onDec)) {
          Icon(Icons.Outlined.Remove, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(6.dp))
        }
        Text(JalaliCalendar.formatTime(hour * 60, strings.isPersian), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        Surface(shape = CircleShape, color = palette.surface, modifier = Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onInc)) {
          Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(6.dp))
        }
      }
    }
  }
}
