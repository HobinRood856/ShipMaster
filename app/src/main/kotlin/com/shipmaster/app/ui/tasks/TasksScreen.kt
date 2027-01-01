package com.shipmaster.app.ui.tasks

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.prefs.TodoViewType
import com.shipmaster.app.domain.filter.TodoBundle
import com.shipmaster.app.domain.filter.TodoFilterEngine
import com.shipmaster.app.domain.filter.TodoSectionKey
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.domain.reminder.ReminderTimeCalculator
import com.shipmaster.app.service.TaskReminderScheduler
import com.shipmaster.app.ui.components.AnimatedCapsuleProgressBar
import com.shipmaster.app.ui.components.CategoryLogo
import com.shipmaster.app.ui.components.JalaliDatePickerDialog
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.ShipMasterEaseOut
import com.shipmaster.app.ui.components.SingleTimePickerDialog
import com.shipmaster.app.ui.components.SubjectEditorSheet
import com.shipmaster.app.ui.components.bounceClick
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor

@Composable
fun TasksScreen(
  uiState: TasksUiState,
  onOpenSettings: () -> Unit,
  onJumpToTimer: () -> Unit,
  onJumpToPlanner: () -> Unit,
  onSelectView: (TodoViewType, Long?) -> Unit,
  onToggleShowCompleted: (Boolean) -> Unit,
  onCycleSort: () -> Unit,
  onAddCategory: (String, Long, SubjectLogoType, String?, String?) -> Unit,
  onUpdateCategory: (CategoryEntity, String, Long, SubjectLogoType, String?, String?) -> Unit,
  onDeleteCategory: (Long) -> Unit,
  onAddTodo: (TodoEditorInput) -> Unit,
  onUpdateTodo: (TodoTaskEntity, TodoEditorInput) -> Unit,
  onToggleTodo: (TodoTaskEntity) -> Unit,
  onDeleteTodo: (Long) -> Unit,
  onClearCompleted: () -> Unit,
  onAddSubtodo: (Long, String, Int?) -> Unit,
  onToggleSubtodo: (SubTodoEntity) -> Unit,
  onDeleteSubtodo: (Long) -> Unit,
  onStartTimerForTarget: (CategoryEntity, Long, Long?) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Tasks, 1 = Subjects
  var showCategoryEditor by remember { mutableStateOf(false) }
  var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var showTodoEditor by remember { mutableStateOf(false) }
  var editingTodo by remember { mutableStateOf<TodoTaskEntity?>(null) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(palette.background),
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
        Text(strings.tasksTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle, tint = palette.textSecondary)
          }
          Surface(
            shape = CircleShape,
            color = palette.monoPrimary,
            modifier = Modifier.size(42.dp).clip(CircleShape).bounceClick {
              if (subTab == 1 || uiState.activeCategories.isEmpty()) {
                editingCategory = null
                showCategoryEditor = true
              } else {
                editingTodo = null
                showTodoEditor = true
              }
            },
          ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.add, tint = palette.onMonoPrimary, modifier = Modifier.padding(10.dp))
          }
        }
      }
    }

    item(key = "segment") {
      MonochromePillSegmentBar(
        options = listOf(strings.segmentTasksList, strings.segmentCategories),
        selectedIndex = subTab,
        onSelect = { subTab = it },
        modifier = Modifier
          .padding(horizontal = 20.dp)
          .coachMarkTarget(CoachMarkTarget.TASKS_SEGMENT, cornerRadius = 100.dp),
      )
    }

    if (subTab == 0) {
      // View filter pills
      item(key = "views") {
        val views = listOf(TodoViewType.TODAY, TodoViewType.ALL, TodoViewType.UPCOMING, TodoViewType.NO_TIME, TodoViewType.IMPORTANT, TodoViewType.COMPLETED)
        LazyRow(
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(views) { vt ->
            val selected = uiState.viewType == vt
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = if (selected) palette.monoPrimary else palette.surface,
              border = BorderStroke(1.dp, if (selected) palette.monoPrimary else palette.border),
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { onSelectView(vt, null) },
            ) {
              Text(
                strings.viewLabel(vt),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
              )
            }
          }
          items(uiState.activeCategories, key = { "cat_${it.id}" }) { cat ->
            val selected = uiState.viewType == TodoViewType.CATEGORY && uiState.filterCategoryId == cat.id
            val c = subjectColor(cat.colorArgb, palette.isDark)
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = if (selected) subjectSoftColor(cat.colorArgb, palette.isDark) else palette.surface,
              border = BorderStroke(1.dp, if (selected) c else palette.border),
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { onSelectView(TodoViewType.CATEGORY, cat.id) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                Text(cat.name, style = MaterialTheme.typography.labelMedium, color = if (selected) c else palette.textSecondary)
              }
            }
          }
        }
      }

      // Summary & quick sort bar
      item(key = "summary_bar") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            "${strings.formatInt(uiState.filtered.completedCount)}/${strings.formatInt(uiState.filtered.totalCount)}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textSecondary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = palette.surface,
              border = BorderStroke(1.dp, palette.border),
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable(onClick = onCycleSort),
            ) {
              Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.SwapVert, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                Text(strings.sortLabel(uiState.sortMode), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              }
            }
            IconButton(onClick = { onToggleShowCompleted(!uiState.showCompleted) }, modifier = Modifier.size(32.dp)) {
              Icon(
                imageVector = if (uiState.showCompleted) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      if (uiState.activeCategories.isEmpty()) {
        item(key = "no_cats") {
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
              Text(strings.noCategoriesYet, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
              Button(
                onClick = { editingCategory = null; showCategoryEditor = true },
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
              ) {
                Text(strings.addCategory)
              }
            }
          }
        }
      } else if (uiState.filtered.sections.isEmpty()) {
        item(key = "empty_todos") {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Text(strings.noTodosHere, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.padding(22.dp))
          }
        }
      } else {
        uiState.filtered.sections.forEach { section ->
          item(key = "sec_${section.key}") {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val secTitle = when (section.key) {
                TodoSectionKey.OVERDUE -> strings.sectionOverdue
                TodoSectionKey.TODAY -> strings.sectionToday
                TodoSectionKey.TOMORROW -> strings.sectionTomorrow
                TodoSectionKey.UPCOMING -> strings.sectionUpcoming
                TodoSectionKey.NO_TIME -> strings.sectionNoTime
                TodoSectionKey.COMPLETED -> strings.sectionCompleted
              }
              Text(
                "$secTitle (${strings.formatInt(section.items.size)})",
                style = MaterialTheme.typography.labelLarge,
                color = if (section.key == TodoSectionKey.OVERDUE) palette.danger else palette.textSecondary,
              )
              if (section.key == TodoSectionKey.COMPLETED) {
                TextButton(onClick = onClearCompleted) {
                  Text(strings.clearCompleted, style = MaterialTheme.typography.labelSmall, color = palette.danger)
                }
              }
            }
          }
          items(section.items, key = { "todo_${it.item.id}" }) { bundle ->
            TodoBundleCard(
              bundle = bundle,
              todayEpochDay = uiState.todayEpochDay,
              subTodoProgressMap = uiState.subTodoProgressMap,
              onToggleTodo = { onToggleTodo(bundle.item) },
              onEditTodo = { editingTodo = bundle.item; showTodoEditor = true },
              onAddSubtodo = { title, est -> onAddSubtodo(bundle.item.id, title, est) },
              onToggleSubtodo = onToggleSubtodo,
              onDeleteSubtodo = onDeleteSubtodo,
              onStartTimer = { subId ->
                onStartTimerForTarget(bundle.category, bundle.item.id, subId)
                onJumpToTimer()
              },
              onSchedule = onJumpToPlanner,
              modifier = Modifier
                .padding(horizontal = 20.dp)
                .animateItem(
                  fadeInSpec = tween(220, easing = ShipMasterEaseOut),
                  fadeOutSpec = tween(150),
                  placementSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                ),
            )
          }
        }
      }
    } else {
      // Unified Subjects / Categories Boxes
      val rows = uiState.activeCategories.chunked(2)
      items(rows, key = { "pair_${it.first().id}" }) { pair ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          pair.forEach { cat ->
            val pending = uiState.pendingCountByCat[cat.id] ?: 0
            val mins = uiState.totalMinutesByCat[cat.id] ?: 0
            val c = subjectColor(cat.colorArgb, palette.isDark)
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = subjectSoftColor(cat.colorArgb, palette.isDark),
              border = BorderStroke(1.dp, c.copy(alpha = 0.35f)),
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .clickable {
                  onSelectView(TodoViewType.CATEGORY, cat.id)
                  subTab = 0
                },
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  CategoryLogo(category = cat, size = 38.dp)
                  IconButton(
                    onClick = { editingCategory = cat; showCategoryEditor = true },
                    modifier = Modifier.size(30.dp),
                  ) {
                    Icon(Icons.Outlined.Edit, contentDescription = strings.edit, tint = c, modifier = Modifier.size(16.dp))
                  }
                }
                Text(cat.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    "${strings.formatInt(pending)} ${if (strings.isPersian) "مانده" else "open"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = c,
                  )
                  if (mins > 0) {
                    Text(
                      JalaliCalendar.formatMinutesShort(mins, strings.isPersian),
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.textSecondary,
                    )
                  }
                }
              }
            }
          }
          if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }

  if (showCategoryEditor) {
    val existing = editingCategory
    SubjectEditorSheet(
      title = if (existing != null) strings.edit else strings.addCategory,
      isHabit = false,
      initialName = existing?.name.orEmpty(),
      initialColorArgb = existing?.colorArgb ?: com.shipmaster.app.domain.color.SubjectColorPalette.defaultCategoryColorArgb,
      initialLogoType = existing?.logoType ?: SubjectLogoType.ICON,
      initialIconKey = existing?.iconKey ?: "work",
      initialImagePath = existing?.imagePath,
      isEditing = existing != null,
      onSave = { name, color, logo, iconKey, imagePath, _, _ ->
        if (existing != null) onUpdateCategory(existing, name, color, logo, iconKey, imagePath)
        else onAddCategory(name, color, logo, iconKey, imagePath)
        showCategoryEditor = false
      },
      onDelete = existing?.let { cat -> { onDeleteCategory(cat.id); showCategoryEditor = false } },
      onDismiss = { showCategoryEditor = false },
    )
  }

  if (showTodoEditor && uiState.activeCategories.isNotEmpty()) {
    val existing = editingTodo
    TodoEditorSheet(
      categories = uiState.activeCategories,
      initialTodo = existing,
      defaultCategoryId = uiState.filterCategoryId ?: uiState.activeCategories.first().id,
      defaultDueDay = when (uiState.viewType) {
        TodoViewType.TODAY -> uiState.todayEpochDay
        TodoViewType.UPCOMING -> uiState.todayEpochDay + 1L
        else -> null
      },
      onSave = { input ->
        if (existing != null) onUpdateTodo(existing, input)
        else onAddTodo(input)
        showTodoEditor = false
      },
      onDelete = existing?.let { t -> { onDeleteTodo(t.id); showTodoEditor = false } },
      onDismiss = { showTodoEditor = false },
    )
  }
}

@Composable
private fun TodoBundleCard(
  bundle: TodoBundle,
  todayEpochDay: Long,
  subTodoProgressMap: Map<Long, SubTodoProgress>,
  onToggleTodo: () -> Unit,
  onEditTodo: () -> Unit,
  onAddSubtodo: (String, Int?) -> Unit,
  onToggleSubtodo: (SubTodoEntity) -> Unit,
  onDeleteSubtodo: (Long) -> Unit,
  onStartTimer: (Long?) -> Unit,
  onSchedule: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val todo = bundle.item
  val cat = bundle.category
  val catColor = subjectColor(cat.colorArgb, palette.isDark)
  val isOverdue = TodoFilterEngine.isOverdue(todo, todayEpochDay)

  var showAddSub by remember(todo.id) { mutableStateOf(false) }
  var subTitle by remember(todo.id) { mutableStateOf("") }
  var subEst by remember(todo.id) { mutableStateOf("") }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = if (todo.isCompleted) palette.surfaceSubtle.copy(alpha = 0.7f) else palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onEditTodo)
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val checkBg by animateColorAsState(
          targetValue = if (todo.isCompleted) catColor else Color.Transparent,
          animationSpec = tween(180),
          label = "todoCheckBg",
        )
        val checkScale by animateFloatAsState(
          targetValue = if (todo.isCompleted) 1.06f else 1f,
          animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
          label = "todoCheckScale",
        )
        Box(
          modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
              scaleX = checkScale
              scaleY = checkScale
            }
            .clip(CircleShape)
            .background(checkBg)
            .border(2.dp, catColor, CircleShape)
            .clickable(onClick = onToggleTodo),
          contentAlignment = Alignment.Center,
        ) {
          androidx.compose.animation.AnimatedVisibility(
            visible = todo.isCompleted,
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140)),
            exit = fadeOut(tween(100)),
          ) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = onSubjectColor(catColor), modifier = Modifier.size(15.dp))
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = todo.title,
            style = MaterialTheme.typography.bodyLarge.copy(
              fontWeight = FontWeight.Medium,
              textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (todo.isCompleted) palette.textMuted else palette.textPrimary,
          )
          val dueText = todo.dueEpochDay?.let { day ->
            val dateLabel = JalaliCalendar.formatRelativeDate(day, todayEpochDay, strings.isPersian)
            val timeLabel = todo.dueMinuteOfDay?.let { JalaliCalendar.formatTime(it, strings.isPersian) }
            if (timeLabel != null) "$dateLabel · $timeLabel" else dateLabel
          }
          val meta = listOfNotNull(
            cat.name,
            dueText,
            if (bundle.subtodos.isNotEmpty()) {
              "${strings.formatInt(bundle.subtodos.count { it.isCompleted })}/${strings.formatInt(bundle.subtodos.size)}"
            } else null,
          ).joinToString(" · ")
          Text(meta, style = MaterialTheme.typography.labelSmall, color = if (isOverdue) palette.danger else catColor)
        }
        if (todo.reminderEnabled && !todo.isCompleted && todo.dueEpochDay != null && todo.dueMinuteOfDay != null) {
          Icon(
            imageVector = if (todo.reminderSound) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
            contentDescription = null,
            tint = if (isOverdue) palette.danger else catColor,
            modifier = Modifier.size(16.dp),
          )
        }
        if (todo.isImportant) {
          Icon(Icons.Outlined.Star, contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = { showAddSub = !showAddSub }, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Outlined.Add, contentDescription = strings.addSubtodo, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
        if (!todo.isCompleted) {
          IconButton(onClick = { onStartTimer(null) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = strings.startWork, tint = catColor, modifier = Modifier.size(18.dp))
          }
        }
      }

      if (bundle.subtodos.isNotEmpty() || showAddSub) {
        HorizontalDivider(color = palette.border)
        Column(
          modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          bundle.subtodos.forEach { sub ->
            val prog = subTodoProgressMap[sub.id]
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onToggleSubtodo(sub) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Outlined.SubdirectoryArrowRight, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                val subCheckBg by animateColorAsState(
                  targetValue = if (sub.isCompleted) catColor else Color.Transparent,
                  animationSpec = tween(180),
                  label = "subCheckBg",
                )
                val subCheckScale by animateFloatAsState(
                  targetValue = if (sub.isCompleted) 1.06f else 1f,
                  animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                  label = "subCheckScale",
                )
                Box(
                  modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                      scaleX = subCheckScale
                      scaleY = subCheckScale
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .background(subCheckBg)
                    .border(1.5.dp, catColor, RoundedCornerShape(6.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  androidx.compose.animation.AnimatedVisibility(
                    visible = sub.isCompleted,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140)),
                    exit = fadeOut(tween(100)),
                  ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = onSubjectColor(catColor), modifier = Modifier.size(12.dp))
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    sub.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                      textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (sub.isCompleted) palette.textMuted else palette.textPrimary,
                  )
                  if (prog != null && (prog.hasEstimate || prog.actualMinutes > 0 || prog.plannedMinutes > 0)) {
                    val info = if (prog.hasEstimate) {
                      "${JalaliCalendar.formatMinutesShort(prog.actualMinutes, strings.isPersian)} / ${JalaliCalendar.formatMinutesShort(prog.estimatedMinutes!!, strings.isPersian)} (${strings.formatInt(prog.actualPercent)}٪) · پلن ${strings.formatInt(prog.plannedPercent)}٪"
                        .let { if (strings.isPersian) it else "${prog.actualMinutes}/${prog.estimatedMinutes}m (${prog.actualPercent}%) · Plan ${prog.plannedPercent}%" }
                    } else {
                      "${JalaliCalendar.formatMinutesShort(prog.actualMinutes, strings.isPersian)} / پلن ${JalaliCalendar.formatMinutesShort(prog.plannedMinutes, strings.isPersian)}"
                        .let { if (strings.isPersian) it else "${prog.actualMinutes}m · Plan ${prog.plannedMinutes}m" }
                    }
                    Text(info, style = MaterialTheme.typography.labelSmall, color = catColor)
                  }
                }
                if (!sub.isCompleted) {
                  IconButton(onClick = { onStartTimer(sub.id) }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = strings.startWork, tint = catColor, modifier = Modifier.size(16.dp))
                  }
                }
                IconButton(onClick = { onDeleteSubtodo(sub.id) }, modifier = Modifier.size(24.dp)) {
                  Icon(Icons.Outlined.Close, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                }
              }
              if (prog != null && prog.hasEstimate) {
                val animPlannedRatio by animateFloatAsState(
                  targetValue = if (prog.plannedMinutes > 0) prog.plannedRatio.coerceIn(0f, 1f) else 0f,
                  animationSpec = tween(420, easing = ShipMasterEaseOut),
                  label = "subPlannedBar",
                )
                val animActualRatio by animateFloatAsState(
                  targetValue = if (prog.actualMinutes > 0) prog.actualRatio.coerceIn(0f, 1f) else 0f,
                  animationSpec = tween(480, easing = ShipMasterEaseOut),
                  label = "subActualBar",
                )
                Box(
                  modifier = Modifier.fillMaxWidth().padding(start = 48.dp, end = 8.dp).height(4.dp).clip(RoundedCornerShape(100.dp)).background(palette.cellEmpty),
                ) {
                  if (animPlannedRatio > 0.001f) {
                    Box(modifier = Modifier.fillMaxWidth(animPlannedRatio).fillMaxHeight().clip(RoundedCornerShape(100.dp)).background(catColor.copy(alpha = 0.28f)))
                  }
                  if (animActualRatio > 0.001f) {
                    Box(modifier = Modifier.fillMaxWidth(animActualRatio).fillMaxHeight().clip(RoundedCornerShape(100.dp)).background(catColor))
                  }
                }
              }
            }
          }

          AnimatedVisibility(visible = showAddSub) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedTextField(
                value = subTitle,
                onValueChange = { subTitle = it },
                placeholder = { Text(strings.addSubtodo, color = palette.textMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = subEst,
                onValueChange = { subEst = it.filter(Char::isDigit).take(4) },
                placeholder = { Text(if (strings.isPersian) "دقیقه" else "min", color = palette.textMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
                modifier = Modifier.width(72.dp),
              )
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.monoPrimary,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).clickable {
                  if (subTitle.trim().isNotEmpty()) {
                    onAddSubtodo(subTitle, subEst.toIntOrNull())
                    subTitle = ""
                    subEst = ""
                    showAddSub = false
                  }
                },
              ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.onMonoPrimary, modifier = Modifier.padding(12.dp))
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
private fun TodoEditorSheet(
  categories: List<CategoryEntity>,
  initialTodo: TodoTaskEntity?,
  defaultCategoryId: Long,
  defaultDueDay: Long?,
  onSave: (TodoEditorInput) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val today = remember { JalaliCalendar.todayEpochDay() }

  var title by remember { mutableStateOf(initialTodo?.title.orEmpty()) }
  var note by remember { mutableStateOf(initialTodo?.note.orEmpty()) }
  var categoryId by remember { mutableStateOf(initialTodo?.categoryId ?: defaultCategoryId) }
  var dueDay by remember { mutableStateOf(initialTodo?.dueEpochDay ?: defaultDueDay) }
  var dueMinute by remember { mutableStateOf(initialTodo?.dueMinuteOfDay) }
  var isImportant by remember { mutableStateOf(initialTodo?.isImportant ?: false) }
  var reminderEnabled by remember { mutableStateOf(initialTodo?.reminderEnabled ?: false) }
  var reminderOffset by remember { mutableIntStateOf(initialTodo?.reminderOffsetMinutes ?: 0) }
  var reminderSound by remember { mutableStateOf(initialTodo?.reminderSound ?: true) }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var notificationDenied by remember { mutableStateOf(false) }

  val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    if (granted) {
      notificationDenied = false
      reminderEnabled = true
    } else {
      notificationDenied = true
      reminderEnabled = false
    }
  }

  fun toggleReminder(enable: Boolean) {
    if (!enable) {
      reminderEnabled = false
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
      notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      notificationDenied = false
      reminderEnabled = true
    }
  }

  fun defaultSuggestedMinute(): Int {
    return if (dueDay == today) {
      val now = JalaliCalendar.currentMinuteOfDay()
      (((now + 60) / 30) * 30).coerceIn(0, 23 * 60 + 30)
    } else {
      9 * 60
    }
  }

  val isCustomDate = dueDay != null && dueDay != today && dueDay != (today + 1L)
  val customDateLabel = if (isCustomDate) {
    JalaliCalendar.formatShortDate(JalaliCalendar.fromEpochDay(dueDay!!), strings.isPersian)
  } else {
    if (strings.isPersian) "انتخاب تاریخ" else "Pick date"
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = palette.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Title row with Important star toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          if (initialTodo != null) strings.edit else strings.addTodo,
          style = MaterialTheme.typography.titleLarge,
          color = palette.textPrimary,
        )
        IconButton(onClick = { isImportant = !isImportant }) {
          Icon(
            imageVector = if (isImportant) Icons.Outlined.Star else Icons.Outlined.StarBorder,
            contentDescription = strings.importantLabel,
            tint = if (isImportant) palette.textPrimary else palette.textMuted,
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(if (strings.isPersian) "عنوان کار" else "Task title") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
        modifier = Modifier.fillMaxWidth(),
      )

      // Subject selector
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories, key = { it.id }) { cat ->
          val selected = cat.id == categoryId
          val c = subjectColor(cat.colorArgb, palette.isDark)
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (selected) subjectSoftColor(cat.colorArgb, palette.isDark) else palette.surfaceSubtle,
            border = BorderStroke(1.dp, if (selected) c else palette.border),
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { categoryId = cat.id },
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
              Text(cat.name, style = MaterialTheme.typography.labelMedium, color = if (selected) c else palette.textSecondary)
            }
          }
        }
      }

      // Date selector chips: Today, Tomorrow, Custom Jalali Date, No Date
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "today") {
          DateOptionChip(
            label = if (strings.isPersian) "امروز" else "Today",
            selected = dueDay == today,
            onClick = { dueDay = today },
          )
        }
        item(key = "tomorrow") {
          DateOptionChip(
            label = if (strings.isPersian) "فردا" else "Tomorrow",
            selected = dueDay == (today + 1L),
            onClick = { dueDay = today + 1L },
          )
        }
        item(key = "custom") {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (isCustomDate) palette.monoPrimary else palette.surfaceSubtle,
            border = BorderStroke(1.dp, if (isCustomDate) palette.monoPrimary else palette.border),
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { showDatePicker = true },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = if (isCustomDate) palette.onMonoPrimary else palette.textSecondary,
                modifier = Modifier.size(15.dp),
              )
              Text(
                customDateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCustomDate) palette.onMonoPrimary else palette.textSecondary,
              )
            }
          }
        }
        item(key = "none") {
          DateOptionChip(
            label = if (strings.isPersian) "بدون تاریخ" else "No date",
            selected = dueDay == null,
            onClick = {
              dueDay = null
              dueMinute = null
              reminderEnabled = false
            },
          )
        }
      }

      // Time of day picker row (available when a date is chosen)
      AnimatedVisibility(visible = dueDay != null) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.surfaceSubtle,
          border = BorderStroke(1.dp, if (dueMinute != null) palette.borderStrong else palette.border),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { showTimePicker = true },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Outlined.Schedule,
              contentDescription = null,
              tint = if (dueMinute != null) palette.textPrimary else palette.textMuted,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (dueMinute != null) {
                  val tStr = JalaliCalendar.formatTime(dueMinute!!, strings.isPersian)
                  if (strings.isPersian) "ساعت $tStr" else "Time: $tStr"
                } else {
                  if (strings.isPersian) "افزودن ساعت (اختیاری)" else "Add time (optional)"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = if (dueMinute != null) FontWeight.SemiBold else FontWeight.Normal,
                  fontFeatureSettings = "tnum",
                ),
                color = if (dueMinute != null) palette.textPrimary else palette.textSecondary,
              )
              if (dueMinute == null) {
                Text(
                  text = if (strings.isPersian) "برای تنظیم یادآور نوتیفیکیشن، ساعت را انتخاب کنید" else "Set a time to enable notification reminders",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
            }
            if (dueMinute != null) {
              IconButton(
                onClick = {
                  dueMinute = null
                  reminderEnabled = false
                },
                modifier = Modifier.size(28.dp),
              ) {
                Icon(Icons.Outlined.Close, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Notification reminder card (available once date + time are both set)
      AnimatedVisibility(visible = dueDay != null && dueMinute != null) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = palette.surfaceSubtle,
          border = BorderStroke(1.dp, if (reminderEnabled) palette.borderStrong else palette.border),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = if (reminderEnabled && reminderSound) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = if (reminderEnabled) palette.textPrimary else palette.textMuted,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = if (strings.isPersian) "یادآور نوتیفیکیشن" else "Notification reminder",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = reminderEnabled,
                onCheckedChange = ::toggleReminder,
                colors = SwitchDefaults.colors(checkedThumbColor = palette.onMonoPrimary, checkedTrackColor = palette.monoPrimary),
              )
            }

            if (notificationDenied) {
              Text(
                text = if (strings.isPersian) "مجوز نوتیفیکیشن داده نشد؛ از تنظیمات گوشی فعال کنید." else "Notification permission denied. Enable it in system settings.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.danger,
              )
            }

            AnimatedVisibility(visible = reminderEnabled) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(ReminderTimeCalculator.presetOffsetsMinutes) { offset ->
                    val selected = reminderOffset == offset
                    val lbl = when (offset) {
                      0 -> if (strings.isPersian) "سر ساعت" else "At time"
                      10 -> if (strings.isPersian) "۱۰د قبل" else "10m before"
                      30 -> if (strings.isPersian) "۳۰د قبل" else "30m before"
                      60 -> if (strings.isPersian) "۱س قبل" else "1h before"
                      else -> if (strings.isPersian) "۱روز قبل" else "1d before"
                    }
                    Surface(
                      shape = RoundedCornerShape(100.dp),
                      color = if (selected) palette.monoPrimary else palette.surface,
                      border = BorderStroke(1.dp, if (selected) palette.monoPrimary else palette.border),
                      modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { reminderOffset = offset },
                    ) {
                      Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                      )
                    }
                  }
                }

                // Sound toggle
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = if (reminderSound) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = if (strings.isPersian) "پخش صدا همراه با یادآور" else "Play sound with reminder",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f),
                  )
                  Switch(
                    checked = reminderSound,
                    onCheckedChange = { reminderSound = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.onMonoPrimary, checkedTrackColor = palette.monoPrimary),
                  )
                }

                // Live trigger time preview
                val triggerMs = ReminderTimeCalculator.computeTriggerEpochMs(dueDay, dueMinute, reminderOffset)
                if (triggerMs != null) {
                  val isPast = triggerMs <= System.currentTimeMillis()
                  val jDate = JalaliCalendar.toJalali(triggerMs)
                  val minOfDay = JalaliCalendar.minuteOfDayFromEpochMs(triggerMs)
                  val previewStr = "${JalaliCalendar.formatFullDate(jDate, strings.isPersian)} · ${JalaliCalendar.formatTime(minOfDay, strings.isPersian)}"
                  Text(
                    text = if (isPast) {
                      if (strings.isPersian) "زمان یادآور گذشته است ($previewStr)" else "Reminder time is in the past ($previewStr)"
                    } else {
                      if (strings.isPersian) "زمان اعلان: $previewStr" else "Notifies: $previewStr"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPast) palette.warning else palette.textMuted,
                  )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !TaskReminderScheduler.canScheduleExact(context)) {
                  Text(
                    text = if (strings.isPersian) "برای دقت دقیق‌تر اعلان، مجوز آلارم دقیق را فعال کنید ←" else "Enable exact alarm permission for precise timing →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable {
                        try {
                          context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                              data = Uri.parse("package:${context.packageName}")
                              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                          )
                        } catch (_: Throwable) {
                          // Fallback to non-exact alarms
                        }
                      }
                      .padding(vertical = 2.dp),
                  )
                }
              }
            }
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

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onDelete != null) TextButton(onClick = onDelete) { Text(strings.delete, color = palette.danger) }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) { Text(strings.cancel, color = palette.textPrimary) }
        Button(
          onClick = {
            if (title.trim().isNotEmpty()) {
              onSave(
                TodoEditorInput(
                  title = title,
                  note = note,
                  categoryId = categoryId,
                  dueEpochDay = dueDay,
                  dueMinuteOfDay = if (dueDay != null) dueMinute else null,
                  isImportant = isImportant,
                  reminderEnabled = dueDay != null && dueMinute != null && reminderEnabled,
                  reminderOffsetMinutes = reminderOffset,
                  reminderSound = reminderSound,
                ),
              )
            }
          },
          enabled = title.trim().isNotEmpty(),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
        ) { Text(strings.save) }
      }
    }
  }

  if (showDatePicker) {
    JalaliDatePickerDialog(
      initialEpochDay = dueDay ?: today,
      onSelect = { picked ->
        dueDay = picked
        showDatePicker = false
      },
      onDismiss = { showDatePicker = false },
    )
  }

  if (showTimePicker) {
    SingleTimePickerDialog(
      initialMinuteOfDay = dueMinute ?: defaultSuggestedMinute(),
      onSelect = { pickedMin ->
        dueMinute = pickedMin
        showTimePicker = false
      },
      onDismiss = { showTimePicker = false },
    )
  }
}

@Composable
private fun DateOptionChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(100.dp),
    color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
    border = BorderStroke(1.dp, if (selected) palette.monoPrimary else palette.border),
    modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable(onClick = onClick),
  ) {
    Text(
      label,
      style = MaterialTheme.typography.labelMedium,
      color = if (selected) palette.onMonoPrimary else palette.textSecondary,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
    )
  }
}
