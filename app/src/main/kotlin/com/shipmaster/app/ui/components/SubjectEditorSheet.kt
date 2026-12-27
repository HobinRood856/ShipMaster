package com.shipmaster.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.domain.color.SubjectColorPalette
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor
import com.shipmaster.app.util.LogoStorage
import kotlinx.coroutines.launch

/**
 * Shared monochrome + color-aware editor bottom sheet for both Categories (Jobs) and Habits.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectEditorSheet(
  title: String,
  isHabit: Boolean,
  initialName: String = "",
  initialColorArgb: Long = if (isHabit) SubjectColorPalette.defaultHabitColorArgb else SubjectColorPalette.defaultCategoryColorArgb,
  initialLogoType: SubjectLogoType = SubjectLogoType.ICON,
  initialIconKey: String? = if (isHabit) "book" else "work",
  initialImagePath: String? = null,
  initialTargetMinutes: Int = 30,
  initialCategoryId: Long? = null,
  availableCategories: List<CategoryEntity> = emptyList(),
  isEditing: Boolean = false,
  onSave: (
    name: String,
    colorArgb: Long,
    logoType: SubjectLogoType,
    iconKey: String?,
    imagePath: String?,
    targetMinutes: Int,
    categoryId: Long?,
  ) -> Unit,
  onDelete: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var name by remember { mutableStateOf(initialName) }
  var colorArgb by remember { mutableLongStateOf(initialColorArgb) }
  var logoType by remember { mutableStateOf(initialLogoType) }
  var iconKey by remember { mutableStateOf(initialIconKey ?: if (isHabit) "book" else "work") }
  var imagePath by remember { mutableStateOf(initialImagePath) }
  var targetMinutes by remember { mutableIntStateOf(initialTargetMinutes.coerceAtLeast(1)) }
  var targetText by remember { mutableStateOf(initialTargetMinutes.coerceAtLeast(1).toString()) }
  var linkedCategoryId by remember { mutableStateOf(initialCategoryId) }

  val imagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val saved = LogoStorage.copyLogoFromUri(context, uri)
        if (saved != null) {
          imagePath = saved
          logoType = SubjectLogoType.IMAGE
        }
      }
    }
  }

  val templates = if (isHabit) CuratedSubjectIcons.habitTemplates else CuratedSubjectIcons.categoryTemplates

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
      Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)

      if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.quickTemplates, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(templates) { tpl ->
              val tName = if (strings.isPersian) tpl.nameFa else tpl.nameEn
              val c = subjectColor(tpl.colorArgb, palette.isDark)
              Surface(
                shape = RoundedCornerShape(100.dp),
                color = subjectSoftColor(tpl.colorArgb, palette.isDark),
                border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                modifier = Modifier
                  .clip(RoundedCornerShape(100.dp))
                  .clickable {
                    name = tName
                    colorArgb = tpl.colorArgb
                    logoType = SubjectLogoType.ICON
                    iconKey = tpl.iconKey
                    if (isHabit) {
                      targetMinutes = tpl.targetMinutes
                      targetText = tpl.targetMinutes.toString()
                    }
                  },
              ) {
                Text(
                  text = tName,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                  color = c,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }
        }
      }

      // Live preview + name input
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        SubjectLogo(
          name = name.ifBlank { if (isHabit) "H" else "S" },
          colorArgb = colorArgb,
          logoType = logoType,
          iconKey = iconKey,
          imagePath = imagePath,
          size = 54.dp,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(if (isHabit) (if (strings.isPersian) "نام عادت" else "Habit name") else (if (strings.isPersian) "نام موضوع / کار" else "Subject name")) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.monoPrimary,
            unfocusedBorderColor = palette.border,
            cursorColor = palette.monoPrimary,
          ),
          modifier = Modifier.weight(1f),
        )
      }

      // Target minutes (habits only)
      if (isHabit) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.targetPerDay, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(10, 15, 30, 45, 60).forEach { preset ->
              val selected = targetMinutes == preset
              Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
                modifier = Modifier
                  .clip(RoundedCornerShape(100.dp))
                  .clickable {
                    targetMinutes = preset
                    targetText = preset.toString()
                  },
              ) {
                Text(
                  text = strings.formatInt(preset),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
            OutlinedTextField(
              value = targetText,
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(4)
                targetText = digits
                digits.toIntOrNull()?.takeIf { it > 0 }?.let { targetMinutes = it }
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.monoPrimary,
                unfocusedBorderColor = palette.border,
              ),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Optional category link for habits
      if (isHabit && availableCategories.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (strings.isPersian) "اتصال به موضوع (اختیاری)" else "Link to Subject (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              val selected = linkedCategoryId == null
              Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
                modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { linkedCategoryId = null },
              ) {
                Text(
                  strings.none,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
            items(availableCategories, key = { it.id }) { cat ->
              val selected = linkedCategoryId == cat.id
              val c = subjectColor(cat.colorArgb, palette.isDark)
              Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (selected) subjectSoftColor(cat.colorArgb, palette.isDark) else palette.surfaceSubtle,
                border = BorderStroke(1.dp, if (selected) c else palette.border),
                modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { linkedCategoryId = cat.id },
              ) {
                Text(
                  cat.name,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) c else palette.textSecondary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      // Color Picker
      SubjectColorPicker(
        selectedArgb = colorArgb,
        onSelectArgb = { colorArgb = it },
      )

      // Logo type switcher
      MonochromePillSegmentBar(
        options = listOf(strings.logoTypeIcon, strings.logoTypeMonogram, strings.logoTypeImage),
        selectedIndex = when (logoType) {
          SubjectLogoType.ICON -> 0
          SubjectLogoType.MONOGRAM -> 1
          SubjectLogoType.IMAGE -> 2
        },
        onSelect = { idx ->
          logoType = when (idx) {
            0 -> SubjectLogoType.ICON
            1 -> SubjectLogoType.MONOGRAM
            else -> SubjectLogoType.IMAGE
          }
        },
      )

      when (logoType) {
        SubjectLogoType.ICON -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CuratedSubjectIcons.all.forEach { opt ->
              val selected = iconKey == opt.key
              val c = subjectColor(colorArgb, palette.isDark)
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) subjectSoftColor(colorArgb, palette.isDark) else palette.surfaceSubtle)
                  .border(1.dp, if (selected) c else Color.Transparent, RoundedCornerShape(12.dp))
                  .clickable { iconKey = opt.key },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = opt.vector,
                  contentDescription = opt.key,
                  tint = if (selected) c else palette.textSecondary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
        SubjectLogoType.IMAGE -> {
          OutlinedButton(
            onClick = {
              imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(strings.pickImage, color = palette.textPrimary)
          }
        }
        SubjectLogoType.MONOGRAM -> Unit
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) {
            Text(strings.delete, color = palette.danger)
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
          Text(strings.cancel, color = palette.textPrimary)
        }
        Button(
          onClick = {
            val clean = name.trim()
            if (clean.isNotEmpty()) {
              onSave(
                clean,
                colorArgb,
                logoType,
                iconKey,
                imagePath,
                targetMinutes.coerceIn(1, 1440),
                linkedCategoryId,
              )
            }
          },
          enabled = name.trim().isNotEmpty(),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.monoPrimary,
            contentColor = palette.onMonoPrimary,
          ),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}
