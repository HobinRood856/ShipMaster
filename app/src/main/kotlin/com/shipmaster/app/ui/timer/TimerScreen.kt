package com.shipmaster.app.ui.timer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.data.db.TodoWithDetails
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.service.ActiveTimerUiState
import com.shipmaster.app.ui.components.AnimatedCapsuleProgressBar
import com.shipmaster.app.ui.components.CategoryLogo
import com.shipmaster.app.ui.components.PulsingLiveDot
import com.shipmaster.app.ui.components.SubjectEditorSheet
import com.shipmaster.app.ui.components.bounceClick
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor

@Composable
fun TimerScreen(
  uiState: TimerScreenUiState,
  onOpenSettings: () -> Unit,
  onSelectCategory: (Long) -> Unit,
  onSelectTodo: (Long, Long) -> Unit,
  onSelectSubtodo: (Long, Long, Long) -> Unit,
  onClearTarget: (Long) -> Unit,
  onStartTimer: (CategoryEntity, Long?, Long?) -> Unit,
  onPauseTimer: (Long) -> Unit,
  onResumeTimer: (Long) -> Unit,
  onRequestFinish: (Long) -> Unit,
  onContinueFromFinish: (Long) -> Unit,
  onSaveFinished: (Long, Long?, Long?, String, Boolean, Boolean) -> Unit,
  onDiscardSession: (Long) -> Unit,
  onAddCategory: (String, Long, SubjectLogoType, String?, String?) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current

  var showAddCategory by remember { mutableStateOf(false) }
  var showTargetPicker by remember { mutableStateOf(false) }
  var pendingStart by remember { mutableStateOf<Triple<CategoryEntity, Long?, Long?>?>(null) }

  val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    pendingStart?.let { (c, t, s) ->
      pendingStart = null
      onStartTimer(c, t, s)
    }
  }

  fun launchTimer(cat: CategoryEntity, todoId: Long?, subId: Long?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
      pendingStart = Triple(cat, todoId, subId)
      notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      onStartTimer(cat, todoId, subId)
    }
  }

  val selectedCat = uiState.selectedCategory
  val activeTimer = uiState.selectedTimer
  val accentColor = selectedCat?.let { subjectColor(it.colorArgb, palette.isDark) } ?: palette.monoPrimary
  val softAccent = selectedCat?.let { subjectSoftColor(it.colorArgb, palette.isDark) } ?: palette.monoSoft

  val currentTodoId = activeTimer?.todoId ?: uiState.selectedTodoId
  val currentSubtodoId = activeTimer?.subtodoId ?: uiState.selectedSubtodoId
  val selectedTodoBundle = uiState.todosForSelectedCategory.firstOrNull { it.task.id == currentTodoId }
  val selectedSubtodo = selectedTodoBundle?.subtodos?.firstOrNull { it.id == currentSubtodoId }
  val subProgress = selectedSubtodo?.id?.let { uiState.subTodoProgressMap[it] }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(palette.background),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(strings.timerTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
          Text(
            "${strings.todayTotalLabel}: ${strings.formatDurationVerbose(uiState.todayTotalMs)}",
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
            modifier = Modifier.size(42.dp).clip(CircleShape).bounceClick { showAddCategory = true },
          ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.addCategory, tint = palette.onMonoPrimary, modifier = Modifier.padding(10.dp))
          }
        }
      }
    }

    if (uiState.categories.isEmpty()) {
      item(key = "empty") {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
          Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(strings.selectSubjectFirst, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Button(
              onClick = { showAddCategory = true },
              shape = RoundedCornerShape(100.dp),
              colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.addCategory)
            }
          }
        }
      }
    } else {
      // Category / Subject Selector Row
      item(key = "subjects_row") {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(uiState.categories, key = { it.id }) { cat ->
            val selected = cat.id == selectedCat?.id
            val timerRunning = uiState.activeTimers[cat.id]?.isRunning == true
            val c = subjectColor(cat.colorArgb, palette.isDark)
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = if (selected) subjectSoftColor(cat.colorArgb, palette.isDark) else palette.surface,
              border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) c else palette.border),
              modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { onSelectCategory(cat.id) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CategoryLogo(category = cat, size = 26.dp, filled = timerRunning)
                Text(
                  text = cat.name,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                  color = if (selected) c else palette.textPrimary,
                )
              }
            }
          }
        }
      }

      // Main Hero Stopwatch Card
      if (selectedCat != null) {
        item(key = "hero_timer") {
          val isRunning = activeTimer?.isRunning == true
          val isPaused = activeTimer?.isPaused == true
          val elapsedMs = activeTimer?.elapsedMs ?: 0L
          val statusColor by animateColorAsState(
            targetValue = if (isRunning) accentColor else palette.textMuted,
            animationSpec = tween(220),
            label = "statusColor",
          )

          Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface,
            border = BorderStroke(if (isRunning) 1.5.dp else 1.dp, if (isRunning) accentColor.copy(alpha = 0.6f) else palette.border),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp)
              .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  CategoryLogo(category = selectedCat, size = 40.dp, filled = isRunning)
                  Column {
                    Text(selectedCat.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      if (isRunning) {
                        PulsingLiveDot(color = accentColor, size = 7.dp)
                      }
                      Text(
                        when {
                          isRunning -> strings.activeNow
                          isPaused -> strings.pausedNow
                          else -> strings.readyToTrack
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                      )
                    }
                  }
                }
              }

              // Optional Todo / Sub-todo target chip
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selectedSubtodo != null || selectedTodoBundle != null) softAccent else palette.surfaceSubtle,
                border = BorderStroke(1.dp, if (selectedSubtodo != null || selectedTodoBundle != null) accentColor.copy(alpha = 0.4f) else palette.border),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { showTargetPicker = true }
                  .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
              ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                      if (selectedSubtodo != null) {
                        Icon(Icons.Outlined.SubdirectoryArrowRight, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                      }
                      Text(
                        text = when {
                          selectedSubtodo != null -> selectedSubtodo.title
                          selectedTodoBundle != null -> selectedTodoBundle.task.title
                          else -> strings.selectTargetOptional
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (selectedSubtodo != null || selectedTodoBundle != null) palette.textPrimary else palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (selectedSubtodo != null || selectedTodoBundle != null) {
                      IconButton(onClick = { onClearTarget(selectedCat.id) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                      }
                    }
                  }
                  if (subProgress != null && subProgress.hasEstimate) {
                    val liveActual = subProgress.actualMinutes + (elapsedMs / 60_000L).toInt()
                    val est = subProgress.estimatedMinutes!!
                    val ratio = (liveActual.toFloat() / est.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      AnimatedCapsuleProgressBar(
                        progress = ratio,
                        fillColor = accentColor,
                        trackColor = palette.cellEmpty,
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                      )
                      Text(
                        text = "${JalaliCalendar.formatMinutesShort(liveActual, strings.isPersian)} / ${JalaliCalendar.formatMinutesShort(est, strings.isPersian)} (${strings.formatPct(liveActual.toFloat() / est.toFloat())})",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                      )
                    }
                  }
                }
              }

              // Giant tabular stopwatch readout
              Text(
                text = strings.formatStopwatch(elapsedMs),
                style = MaterialTheme.typography.displayLarge.copy(
                  fontSize = 52.sp,
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum",
                ),
                color = palette.textPrimary,
              )

              // Controls
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (activeTimer == null || (!isRunning && !isPaused)) {
                  Button(
                    onClick = { launchTimer(selectedCat, currentTodoId, currentSubtodoId) },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onSubjectColor(accentColor)),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                  ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.startWork, style = MaterialTheme.typography.titleMedium)
                  }
                } else {
                  OutlinedButton(
                    onClick = { if (isRunning) onPauseTimer(selectedCat.id) else onResumeTimer(selectedCat.id) },
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.5.dp, palette.borderStrong),
                    modifier = Modifier.weight(1f).height(52.dp),
                  ) {
                    Icon(
                      imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                      contentDescription = null,
                      tint = palette.textPrimary,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) strings.pauseWork else strings.resumeWork, color = palette.textPrimary)
                  }
                  Button(
                    onClick = { onRequestFinish(selectedCat.id) },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onSubjectColor(accentColor)),
                    modifier = Modifier.weight(1f).height(52.dp),
                  ) {
                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.finishWork)
                  }
                }
              }
            }
          }
        }
      }

      // Concurrent active timers strip (if > 1)
      if (uiState.activeTimers.size > 1) {
        item(key = "concurrent_timers") {
          Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(strings.activeTimersBanner, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            uiState.activeTimers.values.forEach { t ->
              val cat = t.category ?: return@forEach
              val c = subjectColor(cat.colorArgb, palette.isDark)
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onSelectCategory(cat.id) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CategoryLogo(category = cat, size = 28.dp, filled = t.isRunning)
                  Text(cat.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary, modifier = Modifier.weight(1f))
                  Text(strings.formatStopwatch(t.elapsedMs), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = c)
                }
              }
            }
          }
        }
      }

      // Today's Recorded Sessions
      item(key = "sessions_header") {
        Text(
          strings.todaySessions,
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
          modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp),
        )
      }

      if (uiState.todayEntries.isEmpty()) {
        item(key = "sessions_empty") {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Text(strings.noSessionsToday, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.padding(20.dp))
          }
        }
      } else {
        items(uiState.todayEntries, key = { it.entry.id }) { item ->
          SessionHistoryRow(item, modifier = Modifier.padding(horizontal = 20.dp))
        }
      }
    }
  }

  // Target Picker Sheet
  if (showTargetPicker && selectedCat != null) {
    TargetPickerSheet(
      category = selectedCat,
      todos = uiState.todosForSelectedCategory,
      subTodoProgressMap = uiState.subTodoProgressMap,
      onSelectTodo = { todoId ->
        onSelectTodo(selectedCat.id, todoId)
        showTargetPicker = false
      },
      onSelectSubtodo = { todoId, subId ->
        onSelectSubtodo(selectedCat.id, todoId, subId)
        showTargetPicker = false
      },
      onDismiss = { showTargetPicker = false },
    )
  }

  // Finish Session Sheet
  uiState.finishSheetTimer?.let { timer ->
    val cat = timer.category ?: return@let
    FinishSessionSheet(
      timer = timer,
      category = cat,
      defaultSyncToActual = uiState.autoSyncTimerToActual,
      onContinue = { onContinueFromFinish(cat.id) },
      onDiscard = { onDiscardSession(cat.id) },
      onSave = { note, markDone, syncToActual ->
        onSaveFinished(cat.id, timer.todoId, timer.subtodoId, note, markDone, syncToActual)
      },
    )
  }

  // Add Category Sheet
  if (showAddCategory) {
    SubjectEditorSheet(
      title = strings.addCategory,
      isHabit = false,
      onSave = { name, color, logoType, iconKey, imagePath, _, _ ->
        onAddCategory(name, color, logoType, iconKey, imagePath)
        showAddCategory = false
      },
      onDismiss = { showAddCategory = false },
    )
  }
}

@Composable
private fun SessionHistoryRow(item: TimeEntryWithDetails, modifier: Modifier = Modifier) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val c = subjectColor(item.resolvedColorArgb, palette.isDark)
  val startMin = JalaliCalendar.minuteOfDayFromEpochMs(item.entry.startEpochMs)
  val endMin = JalaliCalendar.minuteOfDayFromEpochMs(item.entry.endEpochMs)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(modifier = Modifier.width(5.dp).height(38.dp).clip(RoundedCornerShape(100.dp)).background(c))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.resolvedSubtodoTitle.ifBlank { item.resolvedTaskTitle.ifBlank { item.resolvedCategoryName } },
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = listOfNotNull(
            item.resolvedCategoryName.takeIf { it.isNotBlank() },
            JalaliCalendar.formatTimeRange(startMin, endMin, strings.isPersian),
          ).joinToString(" · "),
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
        )
        if (item.entry.note.isNotBlank()) {
          Text(item.entry.note, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      Text(
        text = strings.formatDurationShort(item.entry.durationMs),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
        color = c,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TargetPickerSheet(
  category: CategoryEntity,
  todos: List<TodoWithDetails>,
  subTodoProgressMap: Map<Long, com.shipmaster.app.domain.planner.SubTodoProgress>,
  onSelectTodo: (Long) -> Unit,
  onSelectSubtodo: (Long, Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val c = subjectColor(category.colorArgb, palette.isDark)
  val openTodos = remember(todos) { todos.filter { !it.task.isCompleted } }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = palette.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(strings.selectTargetOptional, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
      if (openTodos.isEmpty()) {
        Text(strings.noTodosHere, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
      } else {
        openTodos.forEach { tw ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceSubtle,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = tw.task.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onSelectTodo(tw.task.id) }.padding(vertical = 2.dp),
              )
              tw.subtodos.filter { !it.isCompleted }.forEach { sub ->
                val prog = subTodoProgressMap[sub.id]
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .clickable { onSelectSubtodo(tw.task.id, sub.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Outlined.SubdirectoryArrowRight, contentDescription = null, tint = c, modifier = Modifier.size(15.dp))
                  Text(sub.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                  if (prog != null && prog.hasEstimate) {
                    Text(
                      "${JalaliCalendar.formatMinutesShort(prog.actualMinutes, strings.isPersian)}/${JalaliCalendar.formatMinutesShort(prog.estimatedMinutes!!, strings.isPersian)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = c,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinishSessionSheet(
  timer: ActiveTimerUiState,
  category: CategoryEntity,
  defaultSyncToActual: Boolean,
  onContinue: () -> Unit,
  onDiscard: () -> Unit,
  onSave: (note: String, markDone: Boolean, syncToActual: Boolean) -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val c = subjectColor(category.colorArgb, palette.isDark)
  var note by remember { mutableStateOf("") }
  var markDone by remember { mutableStateOf(false) }
  var syncActual by remember { mutableStateOf(defaultSyncToActual) }

  ModalBottomSheet(
    onDismissRequest = onContinue,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = palette.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryLogo(category = category, size = 40.dp, filled = true)
        Column {
          Text(strings.finishSessionTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Text(
            "${category.name} · ${strings.formatStopwatch(timer.elapsedMs)}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = c,
          )
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = { Text(strings.sessionNoteHint, color = palette.textMuted) },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(modifier = Modifier.fillMaxWidth().clickable { syncActual = !syncActual }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = syncActual, onCheckedChange = { syncActual = it }, colors = CheckboxDefaults.colors(checkedColor = palette.monoPrimary, checkmarkColor = palette.onMonoPrimary))
        Text(strings.syncToPlannerActual, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
      }

      if (timer.subtodoId != null || timer.todoId != null) {
        Row(modifier = Modifier.fillMaxWidth().clickable { markDone = !markDone }, verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = markDone, onCheckedChange = { markDone = it }, colors = CheckboxDefaults.colors(checkedColor = palette.monoPrimary, checkmarkColor = palette.onMonoPrimary))
          Text(strings.markSubtodoDoneLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onDiscard) { Text(strings.discardSession, color = palette.danger) }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onContinue, shape = RoundedCornerShape(14.dp)) {
          Text(strings.resumeWork, color = palette.textPrimary)
        }
        Button(
          onClick = { onSave(note, markDone, syncActual) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = c, contentColor = onSubjectColor(c)),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}
