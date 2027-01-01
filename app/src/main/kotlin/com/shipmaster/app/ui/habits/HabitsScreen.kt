package com.shipmaster.app.ui.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.domain.color.SubjectColorPalette
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.ui.components.AnimatedCapsuleProgressBar
import com.shipmaster.app.ui.components.HabitLogo
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.ShipMasterEaseOut
import com.shipmaster.app.ui.components.SubjectEditorSheet
import com.shipmaster.app.ui.components.bounceClick
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectShadeColor
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(
  uiState: HabitsUiState,
  onOpenSettings: () -> Unit,
  onLogToday: (Long, Int, String) -> Unit,
  onAddHabit: (String, Long, SubjectLogoType, String?, String?, Int, Long?) -> Unit,
  onUpdateHabit: (HabitEntity, String, Long, SubjectLogoType, String?, String?, Int, Long?) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  var subTab by rememberSaveable { mutableIntStateOf(0) }
  var showEditor by remember { mutableStateOf(false) }
  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
  var loggingItem by remember { mutableStateOf<TodayHabitItem?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().background(palette.background),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(strings.habitsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
          Text(
            "${strings.formatInt(uiState.doneCount)}/${strings.formatInt(uiState.items.size)} · ${strings.formatPct(uiState.overallProgress)}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle, tint = palette.textSecondary)
          }
          Surface(
            shape = CircleShape,
            color = palette.monoPrimary,
            modifier = Modifier
              .size(42.dp)
              .coachMarkTarget(CoachMarkTarget.HABITS_ADD, cornerRadius = 999.dp)
              .clip(CircleShape)
              .bounceClick { editingHabit = null; showEditor = true },
          ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.addHabit, tint = palette.onMonoPrimary, modifier = Modifier.padding(10.dp))
          }
        }
      }
    }

    item(key = "segment") {
      MonochromePillSegmentBar(
        options = listOf(strings.segmentHabitsToday, strings.segmentHabitsManage),
        selectedIndex = subTab,
        onSelect = { subTab = it },
        modifier = Modifier.padding(horizontal = 20.dp),
      )
    }

    if (uiState.items.isEmpty() && subTab == 0) {
      item(key = "empty") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(strings.noHabitsYet, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
            Button(
              onClick = { editingHabit = null; showEditor = true },
              shape = RoundedCornerShape(100.dp),
              colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
            ) { Text(strings.addHabit) }
          }
        }
      }
    } else if (subTab == 0) {
      // Overall progress hero bar
      item(key = "progress_hero") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(strings.today, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
              Text(strings.formatPct(uiState.overallProgress), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            }
            AnimatedCapsuleProgressBar(
              progress = uiState.overallProgress,
              fillColor = palette.monoPrimary,
              trackColor = palette.cellEmpty,
              modifier = Modifier.fillMaxWidth().height(8.dp),
            )
          }
        }
      }

      items(uiState.items, key = { "today_${it.habit.id}" }) { item ->
        val h = item.habit
        val c = subjectColor(h.colorArgb, palette.isDark)
        val shade = subjectShadeColor(h.colorArgb, item.ratio, palette)
        val checkScale by animateFloatAsState(
          targetValue = if (item.isDone) 1.08f else 1f,
          animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
          label = "habitCheckScale",
        )
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, if (item.isDone) c.copy(alpha = 0.5f) else palette.border),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .animateItem(
              fadeInSpec = tween(220, easing = ShipMasterEaseOut),
              fadeOutSpec = tween(150),
              placementSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable { loggingItem = item },
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              HabitLogo(habit = h, size = 42.dp, filled = item.actualMinutes > 0, fillRatio = item.ratio)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(h.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    "${JalaliCalendar.formatMinutesShort(item.actualMinutes, strings.isPersian)} / ${JalaliCalendar.formatMinutesShort(h.targetMinutes, strings.isPersian)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (item.actualMinutes > 0) c else palette.textMuted,
                  )
                  if (item.streak > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                      Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = c, modifier = Modifier.size(13.dp))
                      Text(strings.formatInt(item.streak), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c)
                    }
                  }
                }
              }
              Surface(
                shape = CircleShape,
                color = shade,
                modifier = Modifier
                  .size(38.dp)
                  .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                  }
                  .clip(CircleShape)
                  .bounceClick(targetScale = 0.88f) {
                    onLogToday(h.id, if (item.isDone) 0 else h.targetMinutes, item.note)
                  },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  androidx.compose.animation.AnimatedVisibility(
                    visible = item.isDone,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140)),
                    exit = fadeOut(tween(100)),
                  ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = onSubjectColor(shade), modifier = Modifier.size(20.dp))
                  }
                  if (!item.isDone && item.actualMinutes > 0) {
                    Text(strings.formatPct(item.ratio), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = onSubjectColor(shade))
                  }
                }
              }
            }
            AnimatedCapsuleProgressBar(
              progress = item.ratio,
              fillColor = shade,
              trackColor = palette.cellEmpty,
              minVisibleFraction = 0.04f,
              modifier = Modifier.fillMaxWidth().height(5.dp),
            )
          }
        }
      }
    } else {
      items(uiState.allHabits, key = { "manage_${it.id}" }) { h ->
        val c = subjectColor(h.colorArgb, palette.isDark)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .animateItem(
              fadeInSpec = tween(220, easing = ShipMasterEaseOut),
              fadeOutSpec = tween(150),
              placementSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable {
              editingHabit = h
              showEditor = true
            },
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HabitLogo(habit = h, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(h.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
              Text(JalaliCalendar.formatMinutesVerbose(h.targetMinutes, strings.isPersian), style = MaterialTheme.typography.labelSmall, color = c)
            }
            Icon(Icons.Outlined.Edit, contentDescription = strings.edit, tint = palette.textMuted, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }

  if (showEditor) {
    val existing = editingHabit
    SubjectEditorSheet(
      title = if (existing != null) strings.edit else strings.addHabit,
      isHabit = true,
      initialName = existing?.name.orEmpty(),
      initialColorArgb = existing?.colorArgb ?: SubjectColorPalette.defaultHabitColorArgb,
      initialLogoType = existing?.logoType ?: SubjectLogoType.ICON,
      initialIconKey = existing?.iconKey ?: "book",
      initialImagePath = existing?.imagePath,
      initialTargetMinutes = existing?.targetMinutes ?: 30,
      initialCategoryId = existing?.categoryId,
      availableCategories = uiState.categories,
      isEditing = existing != null,
      onSave = { name, color, logo, iconKey, imagePath, target, catId ->
        if (existing != null) onUpdateHabit(existing, name, color, logo, iconKey, imagePath, target, catId)
        else onAddHabit(name, color, logo, iconKey, imagePath, target, catId)
        showEditor = false
      },
      onDelete = existing?.let { h -> { onDeleteHabit(h.id); showEditor = false } },
      onDismiss = { showEditor = false },
    )
  }

  loggingItem?.let { item ->
    HabitTimeLogSheet(
      item = item,
      onSave = { mins, note ->
        onLogToday(item.habit.id, mins, note)
        loggingItem = null
      },
      onDismiss = { loggingItem = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitTimeLogSheet(
  item: TodayHabitItem,
  onSave: (Int, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val h = item.habit
  val c = subjectColor(h.colorArgb, palette.isDark)
  val maxSlider = (h.targetMinutes * 2).coerceAtLeast(60)
  var minutes by remember { mutableIntStateOf(if (item.actualMinutes > 0) item.actualMinutes else h.targetMinutes) }
  var note by remember { mutableStateOf(item.note) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = palette.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HabitLogo(habit = h, size = 40.dp, filled = true, fillRatio = minutes.toFloat() / h.targetMinutes.coerceAtLeast(1))
        Column {
          Text(h.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Text(
            "${JalaliCalendar.formatMinutesVerbose(minutes, strings.isPersian)} · ${strings.formatPct(minutes.toFloat() / h.targetMinutes.coerceAtLeast(1))}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = c,
          )
        }
      }
      Slider(
        value = minutes.coerceAtMost(maxSlider).toFloat(),
        onValueChange = { minutes = it.roundToInt() },
        valueRange = 0f..maxSlider.toFloat(),
        colors = SliderDefaults.colors(thumbColor = c, activeTrackColor = c, inactiveTrackColor = palette.border),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, h.targetMinutes / 2, h.targetMinutes, (h.targetMinutes * 1.5f).toInt()).distinct().forEach { preset ->
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (minutes == preset) c else palette.surfaceSubtle,
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { minutes = preset },
          ) {
            Text(
              JalaliCalendar.formatMinutesShort(preset, strings.isPersian),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (minutes == preset) onSubjectColor(c) else palette.textSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = { Text(strings.noteHint, color = palette.textMuted) },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
        modifier = Modifier.fillMaxWidth(),
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) { Text(strings.cancel, color = palette.textPrimary) }
        Button(
          onClick = { onSave(minutes, note) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = c, contentColor = onSubjectColor(c)),
        ) { Text(strings.save) }
      }
    }
  }
}
