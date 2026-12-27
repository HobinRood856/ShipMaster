package com.shipmaster.app.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.domain.color.SubjectColorPalette
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.SubjectColorPicker
import com.shipmaster.app.ui.components.TimeRangeStepperRow
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor
import kotlin.math.roundToInt

/**
 * Reusable target picker (Sub-todo / Todo / Habit / Standalone / optionally Distraction).
 */
data class PickedPlanTarget(
  val targetType: PlanTargetType,
  val categoryId: Long? = null,
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val habitId: Long? = null,
  val title: String = "",
  val colorArgb: Long = SubjectColorPalette.defaultStandaloneColorArgb,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanBlockEditorSheet(
  isActualBlock: Boolean,
  epochDay: Long,
  initialStartMinute: Int,
  initialEndMinute: Int,
  initialTarget: PickedPlanTarget? = null,
  initialNote: String = "",
  isEditing: Boolean = false,
  categories: List<CategoryEntity>,
  todos: List<TodoTaskEntity>,
  subtodos: List<SubTodoEntity>,
  habits: List<HabitEntity>,
  subTodoProgressMap: Map<Long, SubTodoProgress>,
  autoSyncHabitLog: Boolean,
  onSave: (
    startMinute: Int,
    endMinute: Int,
    target: PickedPlanTarget,
    note: String,
    syncHabitLog: Boolean,
  ) -> Unit,
  onDelete: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  var startMin by remember { mutableIntStateOf(initialStartMinute.coerceIn(0, 1410)) }
  var endMin by remember { mutableIntStateOf(initialEndMinute.coerceIn(startMin + 15, 1440)) }
  var note by remember { mutableStateOf(initialNote) }
  var targetType by remember {
    mutableStateOf(
      initialTarget?.targetType ?: when {
        subtodos.isNotEmpty() -> PlanTargetType.SUBTODO
        habits.isNotEmpty() -> PlanTargetType.HABIT
        else -> PlanTargetType.STANDALONE
      },
    )
  }
  var selectedCategoryId by remember { mutableStateOf(initialTarget?.categoryId ?: categories.firstOrNull()?.id) }
  var selectedTodoId by remember { mutableStateOf(initialTarget?.todoId) }
  var selectedSubtodoId by remember { mutableStateOf(initialTarget?.subtodoId) }
  var selectedHabitId by remember { mutableStateOf(initialTarget?.habitId ?: habits.firstOrNull()?.id) }
  var standaloneTitle by remember { mutableStateOf(initialTarget?.title.orEmpty()) }
  var standaloneColor by remember {
    mutableLongStateOf(initialTarget?.colorArgb ?: SubjectColorPalette.defaultStandaloneColorArgb)
  }
  var syncHabit by remember { mutableStateOf(autoSyncHabitLog) }

  val targetTypes = remember(isActualBlock) {
    if (isActualBlock) {
      listOf(PlanTargetType.SUBTODO, PlanTargetType.HABIT, PlanTargetType.STANDALONE, PlanTargetType.DISTRACTION)
    } else {
      listOf(PlanTargetType.SUBTODO, PlanTargetType.TODO, PlanTargetType.HABIT, PlanTargetType.STANDALONE)
    }
  }

  val filteredTodos = remember(todos, selectedCategoryId) {
    todos.filter { (selectedCategoryId == null || it.categoryId == selectedCategoryId) }
      .sortedWith(compareBy<TodoTaskEntity> { it.isCompleted }.thenByDescending { it.id })
  }
  val filteredSubtodos = remember(subtodos, selectedTodoId) {
    if (selectedTodoId == null) emptyList()
    else subtodos.filter { it.todoId == selectedTodoId }.sortedWith(compareBy<SubTodoEntity> { it.isCompleted }.thenBy { it.id })
  }

  val dateLabel = JalaliCalendar.formatRelativeDate(epochDay, JalaliCalendar.todayEpochDay(), strings.isPersian)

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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (isActualBlock) strings.addActualBlock else strings.addPlanBlock,
          style = MaterialTheme.typography.titleLarge,
          color = palette.textPrimary,
        )
        Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
      }

      // Time Range
      TimeRangeStepperRow(
        startMinute = startMin,
        endMinute = endMin,
        onStartChange = { startMin = it },
        onEndChange = { endMin = it },
      )

      // Target Type Selector
      MonochromePillSegmentBar(
        options = targetTypes.map {
          when (it) {
            PlanTargetType.SUBTODO -> strings.targetSubtodo
            PlanTargetType.TODO -> strings.targetTodo
            PlanTargetType.HABIT -> strings.targetHabit
            PlanTargetType.STANDALONE -> strings.targetStandalone
            PlanTargetType.DISTRACTION -> strings.targetDistraction
          }
        },
        selectedIndex = targetTypes.indexOf(targetType).coerceAtLeast(0),
        onSelect = { idx ->
          targetType = targetTypes[idx]
          if (targetType == PlanTargetType.DISTRACTION && standaloneTitle.isBlank()) {
            standaloneTitle = strings.targetDistraction
            standaloneColor = SubjectColorPalette.distractionColorArgb
          }
        },
      )

      // Dynamic target pickers
      TargetPickerBody(
        targetType = targetType,
        categories = categories,
        todos = filteredTodos,
        subtodos = filteredSubtodos,
        habits = habits,
        subTodoProgressMap = subTodoProgressMap,
        selectedCategoryId = selectedCategoryId,
        selectedTodoId = selectedTodoId,
        selectedSubtodoId = selectedSubtodoId,
        selectedHabitId = selectedHabitId,
        standaloneTitle = standaloneTitle,
        standaloneColor = standaloneColor,
        plannedSlotMinutes = (endMin - startMin).coerceAtLeast(0),
        onSelectCategory = {
          selectedCategoryId = it
          selectedTodoId = null
          selectedSubtodoId = null
        },
        onSelectTodo = {
          selectedTodoId = it
          selectedSubtodoId = null
        },
        onSelectSubtodo = { selectedSubtodoId = it },
        onSelectHabit = { selectedHabitId = it },
        onStandaloneTitleChange = { standaloneTitle = it },
        onStandaloneColorChange = { standaloneColor = it },
      )

      if (isActualBlock && !isEditing && targetType == PlanTargetType.HABIT && selectedHabitId != null) {
        Row(
          modifier = Modifier.fillMaxWidth().clickable { syncHabit = !syncHabit },
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = syncHabit,
            onCheckedChange = { syncHabit = it },
            colors = CheckboxDefaults.colors(checkedColor = palette.monoPrimary, checkmarkColor = palette.onMonoPrimary),
          )
          Text(strings.syncHabitLogLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = { Text(strings.noteHint, color = palette.textMuted) },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = palette.monoPrimary,
          unfocusedBorderColor = palette.border,
          cursorColor = palette.monoPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      val resolvedTarget = resolvePickedTarget(
        targetType = targetType,
        categories = categories,
        todos = todos,
        subtodos = subtodos,
        habits = habits,
        selectedCategoryId = selectedCategoryId,
        selectedTodoId = selectedTodoId,
        selectedSubtodoId = selectedSubtodoId,
        selectedHabitId = selectedHabitId,
        standaloneTitle = standaloneTitle,
        standaloneColor = standaloneColor,
        fallbackDistractionTitle = strings.targetDistraction,
      )
      val canSave = resolvedTarget != null

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) { Text(strings.delete, color = palette.danger) }
        }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
          Text(strings.cancel, color = palette.textPrimary)
        }
        Button(
          onClick = {
            if (resolvedTarget != null) {
              onSave(startMin, endMin, resolvedTarget, note, syncHabit)
            }
          },
          enabled = canSave,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}

@Composable
private fun TargetPickerBody(
  targetType: PlanTargetType,
  categories: List<CategoryEntity>,
  todos: List<TodoTaskEntity>,
  subtodos: List<SubTodoEntity>,
  habits: List<HabitEntity>,
  subTodoProgressMap: Map<Long, SubTodoProgress>,
  selectedCategoryId: Long?,
  selectedTodoId: Long?,
  selectedSubtodoId: Long?,
  selectedHabitId: Long?,
  standaloneTitle: String,
  standaloneColor: Long,
  plannedSlotMinutes: Int,
  onSelectCategory: (Long) -> Unit,
  onSelectTodo: (Long) -> Unit,
  onSelectSubtodo: (Long) -> Unit,
  onSelectHabit: (Long) -> Unit,
  onStandaloneTitleChange: (String) -> Unit,
  onStandaloneColorChange: (Long) -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  when (targetType) {
    PlanTargetType.SUBTODO, PlanTargetType.TODO -> {
      if (categories.isEmpty()) {
        Text(strings.selectSubjectFirst, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories, key = { it.id }) { cat ->
              val selected = cat.id == selectedCategoryId
              val c = subjectColor(cat.colorArgb, palette.isDark)
              Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (selected) subjectSoftColor(cat.colorArgb, palette.isDark) else palette.surfaceSubtle,
                border = BorderStroke(1.dp, if (selected) c else palette.border),
                modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { onSelectCategory(cat.id) },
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

          if (todos.isEmpty()) {
            Text(strings.noTodosHere, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(todos, key = { it.id }) { task ->
                val selected = task.id == selectedTodoId
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
                  modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSelectTodo(task.id) },
                ) {
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (selected) palette.onMonoPrimary else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }

          if (targetType == PlanTargetType.SUBTODO && selectedTodoId != null) {
            if (subtodos.isEmpty()) {
              Text(
                text = if (strings.isPersian) "این تودو زیرتودویی ندارد — تب «تودو» را انتخاب کنید" else "No sub-todos yet — switch to Task tab",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                subtodos.forEach { sub ->
                  val selected = sub.id == selectedSubtodoId
                  val cat = categories.firstOrNull { it.id == selectedCategoryId }
                  val accent = cat?.let { subjectColor(it.colorArgb, palette.isDark) } ?: palette.monoPrimary
                  val progress = subTodoProgressMap[sub.id]
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) (cat?.let { subjectSoftColor(it.colorArgb, palette.isDark) } ?: palette.monoSoft) else palette.surfaceSubtle,
                    border = BorderStroke(1.dp, if (selected) accent else palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectSubtodo(sub.id) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(sub.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.textPrimary)
                        val est = sub.estimatedMinutes
                        if (est != null && est > 0) {
                          val nextTotal = (progress?.plannedMinutes ?: 0) + plannedSlotMinutes
                          val pct = ((plannedSlotMinutes.toFloat() / est.toFloat()) * 100f).toInt()
                          val info = if (strings.isPersian) {
                            "زمان تخمینی: ${strings.formatInt(est)}د · این بلوک ≈ ${strings.formatInt(pct)}٪ (مجموع پلن ${strings.formatInt(nextTotal)}د)"
                          } else {
                            "Est: ${est}m · this block ≈ $pct% (planned total ${nextTotal}m)"
                          }
                          Text(info, style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                      }
                      if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    PlanTargetType.HABIT -> {
      if (habits.isEmpty()) {
        Text(strings.noHabitsYet, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          habits.forEach { habit ->
            val selected = habit.id == selectedHabitId
            val c = subjectColor(habit.colorArgb, palette.isDark)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selected) subjectSoftColor(habit.colorArgb, palette.isDark) else palette.surfaceSubtle,
              border = BorderStroke(1.dp, if (selected) c else palette.border),
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectHabit(habit.id) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                Text(habit.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.textPrimary, modifier = Modifier.weight(1f))
                Text(
                  JalaliCalendar.formatMinutesShort(habit.targetMinutes, strings.isPersian),
                  style = MaterialTheme.typography.labelSmall,
                  color = c,
                )
              }
            }
          }
        }
      }
    }

    PlanTargetType.STANDALONE, PlanTargetType.DISTRACTION -> {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val quickPresets = if (targetType == PlanTargetType.DISTRACTION) {
          if (strings.isPersian) listOf("شبکه اجتماعی", "وب‌گردی", "استراحت طولانی", "توقف ناخواسته")
          else listOf("Social Media", "Browsing", "Long Break", "Interruption")
        } else {
          if (strings.isPersian) listOf("ناهار", "شام", "صبحانه", "استراحت", "رفت‌وآمد", "جلسه")
          else listOf("Lunch", "Dinner", "Breakfast", "Break", "Commute", "Meeting")
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(quickPresets) { preset ->
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = palette.surfaceSubtle,
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { onStandaloneTitleChange(preset) },
            ) {
              Text(preset, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
          }
        }
        OutlinedTextField(
          value = standaloneTitle,
          onValueChange = onStandaloneTitleChange,
          label = { Text(if (strings.isPersian) "عنوان فعالیت" else "Activity title") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.monoPrimary,
            unfocusedBorderColor = palette.border,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
        SubjectColorPicker(selectedArgb = standaloneColor, onSelectArgb = onStandaloneColorChange)
      }
    }
  }
}

private fun resolvePickedTarget(
  targetType: PlanTargetType,
  categories: List<CategoryEntity>,
  todos: List<TodoTaskEntity>,
  subtodos: List<SubTodoEntity>,
  habits: List<HabitEntity>,
  selectedCategoryId: Long?,
  selectedTodoId: Long?,
  selectedSubtodoId: Long?,
  selectedHabitId: Long?,
  standaloneTitle: String,
  standaloneColor: Long,
  fallbackDistractionTitle: String,
): PickedPlanTarget? = when (targetType) {
  PlanTargetType.SUBTODO -> {
    val sub = subtodos.firstOrNull { it.id == selectedSubtodoId } ?: return null
    val task = todos.firstOrNull { it.id == sub.todoId }
    val cat = categories.firstOrNull { it.id == (task?.categoryId ?: selectedCategoryId) }
    PickedPlanTarget(
      targetType = PlanTargetType.SUBTODO,
      categoryId = cat?.id,
      todoId = task?.id,
      subtodoId = sub.id,
      title = sub.title,
      colorArgb = cat?.colorArgb ?: SubjectColorPalette.defaultCategoryColorArgb,
    )
  }
  PlanTargetType.TODO -> {
    val task = todos.firstOrNull { it.id == selectedTodoId } ?: return null
    val cat = categories.firstOrNull { it.id == task.categoryId }
    PickedPlanTarget(
      targetType = PlanTargetType.TODO,
      categoryId = cat?.id,
      todoId = task.id,
      title = task.title,
      colorArgb = cat?.colorArgb ?: SubjectColorPalette.defaultCategoryColorArgb,
    )
  }
  PlanTargetType.HABIT -> {
    val habit = habits.firstOrNull { it.id == selectedHabitId } ?: return null
    PickedPlanTarget(
      targetType = PlanTargetType.HABIT,
      categoryId = habit.categoryId,
      habitId = habit.id,
      title = habit.name,
      colorArgb = habit.colorArgb,
    )
  }
  PlanTargetType.STANDALONE -> {
    val title = standaloneTitle.trim()
    if (title.isEmpty()) null
    else PickedPlanTarget(PlanTargetType.STANDALONE, title = title, colorArgb = standaloneColor)
  }
  PlanTargetType.DISTRACTION -> {
    PickedPlanTarget(
      PlanTargetType.DISTRACTION,
      title = standaloneTitle.trim().ifBlank { fallbackDistractionTitle },
      colorArgb = standaloneColor,
    )
  }
}

/**
 * Ultra-fast review sheet implementing:
 * - Done (100%)
 * - Partial / Split ("نصف زمانشو گذاشتم و نصفشو کار دیگه کردم")
 * - Missed (with reason note)
 * - Replaced (pick what happened instead)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanReviewSheet(
  plan: PlanBlockEntity,
  categories: List<CategoryEntity>,
  todos: List<TodoTaskEntity>,
  subtodos: List<SubTodoEntity>,
  habits: List<HabitEntity>,
  subTodoProgressMap: Map<Long, SubTodoProgress>,
  autoSyncHabitLog: Boolean,
  onSubmitReview: (
    status: PlanReviewStatus,
    reviewNote: String,
    plannedMinutesSpent: Int,
    otherTarget: PickedPlanTarget?,
    syncHabitLog: Boolean,
    markSubtodoDone: Boolean,
  ) -> Unit,
  onStartTimer: (() -> Unit)?,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val planColor = subjectColor(plan.colorSnapshotArgb, palette.isDark)

  var status by remember {
    mutableStateOf(
      if (plan.reviewStatus == PlanReviewStatus.UNREVIEWED) PlanReviewStatus.DONE else plan.reviewStatus,
    )
  }
  var reviewNote by remember { mutableStateOf(plan.reviewNote) }
  var spentMinutes by remember {
    mutableIntStateOf((plan.durationMinutes / 2).coerceIn(5, (plan.durationMinutes - 5).coerceAtLeast(5)))
  }
  var syncHabit by remember { mutableStateOf(autoSyncHabitLog) }
  var markSubtodoDone by remember { mutableStateOf(false) }

  var otherType by remember { mutableStateOf(PlanTargetType.DISTRACTION) }
  var otherCatId by remember { mutableStateOf(categories.firstOrNull()?.id) }
  var otherTodoId by remember { mutableStateOf<Long?>(null) }
  var otherSubId by remember { mutableStateOf<Long?>(null) }
  var otherHabitId by remember { mutableStateOf(habits.firstOrNull()?.id) }
  var otherTitle by remember { mutableStateOf("") }
  var otherColor by remember { mutableLongStateOf(SubjectColorPalette.distractionColorArgb) }

  val statusOptions = listOf(
    PlanReviewStatus.DONE,
    PlanReviewStatus.PARTIAL,
    PlanReviewStatus.MISSED,
    PlanReviewStatus.REPLACED,
  )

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
      // Header card with subject color strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .width(5.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(planColor),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(plan.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
            Text(
              "${JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, plan.endMinuteOfDay, strings.isPersian)} · ${JalaliCalendar.formatMinutesVerbose(plan.durationMinutes, strings.isPersian)}",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textMuted,
            )
          }
        }
        if (onStartTimer != null) {
          Surface(
            shape = CircleShape,
            color = subjectSoftColor(plan.colorSnapshotArgb, palette.isDark),
            border = BorderStroke(1.dp, planColor),
            modifier = Modifier.size(42.dp).clip(CircleShape).clickable {
              onStartTimer()
              onDismiss()
            },
          ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = strings.startWork, tint = planColor, modifier = Modifier.padding(10.dp))
          }
        }
      }

      // Status Selector Grid
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        statusOptions.forEach { opt ->
          val selected = status == opt
          val icon = when (opt) {
            PlanReviewStatus.DONE -> Icons.Outlined.Check
            PlanReviewStatus.PARTIAL -> Icons.Outlined.SwapHoriz
            PlanReviewStatus.MISSED -> Icons.Outlined.Close
            PlanReviewStatus.REPLACED -> Icons.Outlined.SwapHoriz
            PlanReviewStatus.UNREVIEWED -> Icons.Outlined.Schedule
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
            border = BorderStroke(1.dp, if (selected) palette.monoPrimary else palette.border),
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { status = opt },
          ) {
            Column(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(icon, contentDescription = null, tint = if (selected) palette.onMonoPrimary else palette.textSecondary, modifier = Modifier.size(18.dp))
              Text(
                text = when (opt) {
                  PlanReviewStatus.DONE -> if (strings.isPersian) "انجام شد" else "Done"
                  PlanReviewStatus.PARTIAL -> if (strings.isPersian) "تقسیم" else "Split"
                  PlanReviewStatus.MISSED -> if (strings.isPersian) "نشد" else "Missed"
                  PlanReviewStatus.REPLACED -> if (strings.isPersian) "جایگزین" else "Other"
                  else -> ""
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Split Slider when PARTIAL
      if (status == PlanReviewStatus.PARTIAL && plan.durationMinutes >= 10) {
        val maxSpent = (plan.durationMinutes - 5).coerceAtLeast(5)
        val splitMin = plan.startMinuteOfDay + spentMinutes
        val restMin = (plan.durationMinutes - spentMinutes).coerceAtLeast(0)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = palette.surfaceSubtle,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(strings.splitTimeLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
              Text(
                "${JalaliCalendar.formatMinutesShort(spentMinutes, strings.isPersian)} / ${JalaliCalendar.formatMinutesShort(plan.durationMinutes, strings.isPersian)}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = planColor,
              )
            }
            Slider(
              value = spentMinutes.toFloat(),
              onValueChange = { spentMinutes = it.roundToInt().coerceIn(5, maxSpent) },
              valueRange = 5f..maxSpent.toFloat(),
              colors = SliderDefaults.colors(thumbColor = planColor, activeTrackColor = planColor, inactiveTrackColor = palette.border),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val target = (plan.durationMinutes * frac).roundToInt().coerceIn(5, maxSpent)
                Surface(
                  shape = RoundedCornerShape(100.dp),
                  color = palette.surface,
                  border = BorderStroke(1.dp, palette.border),
                  modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { spentMinutes = target },
                ) {
                  Text(strings.formatPct(frac), style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
              }
            }
            Text(
              text = if (strings.isPersian) {
                "• ${JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, splitMin, true)}: ${plan.title}\n• ${JalaliCalendar.formatTimeRange(splitMin, plan.endMinuteOfDay, true)}: کار دیگر (${JalaliCalendar.formatMinutesShort(restMin, true)})"
              } else {
                "• ${JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, splitMin, false)}: ${plan.title}\n• ${JalaliCalendar.formatTimeRange(splitMin, plan.endMinuteOfDay, false)}: Other (${JalaliCalendar.formatMinutesShort(restMin, false)})"
              },
              style = MaterialTheme.typography.labelSmall,
              color = palette.textMuted,
            )
          }
        }
      }

      // What actually happened picker for PARTIAL or REPLACED
      if (status == PlanReviewStatus.PARTIAL || status == PlanReviewStatus.REPLACED) {
        Text(strings.whatActuallyHappened, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
        val otherTypes = listOf(PlanTargetType.DISTRACTION, PlanTargetType.STANDALONE, PlanTargetType.SUBTODO, PlanTargetType.HABIT)
        MonochromePillSegmentBar(
          options = otherTypes.map {
            when (it) {
              PlanTargetType.DISTRACTION -> strings.targetDistraction
              PlanTargetType.STANDALONE -> strings.targetStandalone
              PlanTargetType.SUBTODO -> strings.targetSubtodo
              PlanTargetType.HABIT -> strings.targetHabit
              PlanTargetType.TODO -> strings.targetTodo
            }
          },
          selectedIndex = otherTypes.indexOf(otherType).coerceAtLeast(0),
          onSelect = { idx ->
            otherType = otherTypes[idx]
            otherColor = if (otherType == PlanTargetType.DISTRACTION) SubjectColorPalette.distractionColorArgb
            else SubjectColorPalette.defaultStandaloneColorArgb
          },
        )
        TargetPickerBody(
          targetType = otherType,
          categories = categories,
          todos = todos.filter { otherCatId == null || it.categoryId == otherCatId },
          subtodos = if (otherTodoId == null) emptyList() else subtodos.filter { it.todoId == otherTodoId },
          habits = habits,
          subTodoProgressMap = subTodoProgressMap,
          selectedCategoryId = otherCatId,
          selectedTodoId = otherTodoId,
          selectedSubtodoId = otherSubId,
          selectedHabitId = otherHabitId,
          standaloneTitle = otherTitle,
          standaloneColor = otherColor,
          plannedSlotMinutes = if (status == PlanReviewStatus.PARTIAL) (plan.durationMinutes - spentMinutes) else plan.durationMinutes,
          onSelectCategory = { otherCatId = it; otherTodoId = null; otherSubId = null },
          onSelectTodo = { otherTodoId = it; otherSubId = null },
          onSelectSubtodo = { otherSubId = it },
          onSelectHabit = { otherHabitId = it },
          onStandaloneTitleChange = { otherTitle = it },
          onStandaloneColorChange = { otherColor = it },
        )
      }

      // Sync checkboxes
      if ((status == PlanReviewStatus.DONE || status == PlanReviewStatus.PARTIAL) && plan.targetType == PlanTargetType.HABIT) {
        Row(modifier = Modifier.fillMaxWidth().clickable { syncHabit = !syncHabit }, verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = syncHabit, onCheckedChange = { syncHabit = it }, colors = CheckboxDefaults.colors(checkedColor = palette.monoPrimary, checkmarkColor = palette.onMonoPrimary))
          Text(strings.syncHabitLogLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
      }
      if ((status == PlanReviewStatus.DONE || status == PlanReviewStatus.PARTIAL) && (plan.subtodoId != null || plan.todoId != null)) {
        Row(modifier = Modifier.fillMaxWidth().clickable { markSubtodoDone = !markSubtodoDone }, verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = markSubtodoDone, onCheckedChange = { markSubtodoDone = it }, colors = CheckboxDefaults.colors(checkedColor = palette.monoPrimary, checkmarkColor = palette.onMonoPrimary))
          Text(strings.markSubtodoDoneLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
      }

      OutlinedTextField(
        value = reviewNote,
        onValueChange = { reviewNote = it },
        placeholder = {
          Text(
            if (status == PlanReviewStatus.MISSED || status == PlanReviewStatus.REPLACED) strings.missedReasonHint else strings.noteHint,
            color = palette.textMuted,
          )
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.monoPrimary, unfocusedBorderColor = palette.border),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onDelete) { Text(strings.delete, color = palette.danger) }
        TextButton(onClick = onEdit) { Text(strings.edit, color = palette.textSecondary) }
        Spacer(modifier = Modifier.weight(1f))
        Button(
          onClick = {
            val otherTarget = if (status == PlanReviewStatus.PARTIAL || status == PlanReviewStatus.REPLACED) {
              resolvePickedTarget(
                targetType = otherType,
                categories = categories,
                todos = todos,
                subtodos = subtodos,
                habits = habits,
                selectedCategoryId = otherCatId,
                selectedTodoId = otherTodoId,
                selectedSubtodoId = otherSubId,
                selectedHabitId = otherHabitId,
                standaloneTitle = otherTitle,
                standaloneColor = otherColor,
                fallbackDistractionTitle = strings.targetDistraction,
              ) ?: PickedPlanTarget(PlanTargetType.DISTRACTION, title = strings.targetDistraction, colorArgb = SubjectColorPalette.distractionColorArgb)
            } else null

            onSubmitReview(status, reviewNote, spentMinutes, otherTarget, syncHabit, markSubtodoDone)
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = palette.monoPrimary, contentColor = palette.onMonoPrimary),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}
