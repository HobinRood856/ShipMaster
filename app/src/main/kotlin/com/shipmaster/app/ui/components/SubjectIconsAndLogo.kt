package com.shipmaster.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor
import java.io.File

data class CuratedIconOption(val key: String, val vector: ImageVector)

data class SubjectTemplate(
  val nameFa: String,
  val nameEn: String,
  val iconKey: String,
  val colorArgb: Long,
  val targetMinutes: Int = 30,
)

object CuratedSubjectIcons {
  val all: List<CuratedIconOption> = listOf(
    CuratedIconOption("work", Icons.Outlined.WorkOutline),
    CuratedIconOption("code", Icons.Outlined.Code),
    CuratedIconOption("terminal", Icons.Outlined.Terminal),
    CuratedIconOption("school", Icons.Outlined.School),
    CuratedIconOption("book", Icons.AutoMirrored.Outlined.MenuBook),
    CuratedIconOption("translate", Icons.Outlined.Translate),
    CuratedIconOption("journal", Icons.Outlined.EditNote),
    CuratedIconOption("pen", Icons.Outlined.Edit),
    CuratedIconOption("home", Icons.Outlined.Home),
    CuratedIconOption("shop", Icons.Outlined.ShoppingBag),
    CuratedIconOption("fitness", Icons.Outlined.FitnessCenter),
    CuratedIconOption("run", Icons.AutoMirrored.Outlined.DirectionsRun),
    CuratedIconOption("walk", Icons.AutoMirrored.Outlined.DirectionsWalk),
    CuratedIconOption("bike", Icons.AutoMirrored.Outlined.DirectionsBike),
    CuratedIconOption("swim", Icons.Outlined.Pool),
    CuratedIconOption("yoga", Icons.Outlined.SelfImprovement),
    CuratedIconOption("meditate", Icons.Outlined.Spa),
    CuratedIconOption("water", Icons.Outlined.WaterDrop),
    CuratedIconOption("sleep", Icons.Outlined.Bedtime),
    CuratedIconOption("heart", Icons.Outlined.FavoriteBorder),
    CuratedIconOption("food", Icons.Outlined.Restaurant),
    CuratedIconOption("coffee", Icons.Outlined.Coffee),
    CuratedIconOption("sun", Icons.Outlined.WbSunny),
    CuratedIconOption("leaf", Icons.Outlined.Eco),
    CuratedIconOption("brain", Icons.Outlined.Psychology),
    CuratedIconOption("cpu", Icons.Outlined.Memory),
    CuratedIconOption("build", Icons.Outlined.Build),
    CuratedIconOption("layers", Icons.Outlined.Layers),
    CuratedIconOption("brush", Icons.Outlined.Brush),
    CuratedIconOption("palette", Icons.Outlined.Palette),
    CuratedIconOption("camera", Icons.Outlined.CameraAlt),
    CuratedIconOption("music", Icons.Outlined.MusicNote),
    CuratedIconOption("headphones", Icons.Outlined.Headphones),
    CuratedIconOption("savings", Icons.Outlined.Savings),
    CuratedIconOption("target", Icons.Outlined.TrackChanges),
    CuratedIconOption("timer", Icons.Outlined.Timer),
    CuratedIconOption("clean", Icons.Outlined.CleaningServices),
    CuratedIconOption("explore", Icons.Outlined.Explore),
    CuratedIconOption("globe", Icons.Outlined.Public),
    CuratedIconOption("rocket", Icons.Outlined.RocketLaunch),
    CuratedIconOption("shield", Icons.Outlined.Shield),
    CuratedIconOption("anchor", Icons.Outlined.Anchor),
    CuratedIconOption("flame", Icons.Outlined.LocalFireDepartment),
    CuratedIconOption("bolt", Icons.Outlined.Bolt),
    CuratedIconOption("star", Icons.Outlined.StarOutline),
    CuratedIconOption("trophy", Icons.Outlined.EmojiEvents),
    CuratedIconOption("sparkle", Icons.Outlined.AutoAwesome),
  )

  private val map = all.associateBy { it.key }

  fun vectorFor(key: String?): ImageVector = map[key]?.vector ?: Icons.Outlined.TrackChanges

  val categoryTemplates = listOf(
    SubjectTemplate("کار و پروژه", "Work", "work", 0xFF2563EBL),
    SubjectTemplate("برنامه‌نویسی", "Coding", "code", 0xFF06B6D4L),
    SubjectTemplate("دانشگاه / مطالعه", "Study", "school", 0xFF8B5CF6L),
    SubjectTemplate("شخصی", "Personal", "home", 0xFF10B981L),
    SubjectTemplate("مالی", "Finance", "savings", 0xFFF59E0BL),
    SubjectTemplate("خلاقیت و طراحی", "Design", "palette", 0xFFEC4899L),
    SubjectTemplate("خرید و کارهای روزمره", "Errands", "shop", 0xFFF97316L),
  )

  val habitTemplates = listOf(
    SubjectTemplate("کتاب خواندن", "Reading", "book", 0xFF16A34AL, 30),
    SubjectTemplate("ورزش", "Workout", "fitness", 0xFF2563EBL, 45),
    SubjectTemplate("مدیتیشن", "Meditation", "meditate", 0xFF8B5CF6L, 15),
    SubjectTemplate("یادگیری زبان", "Language", "translate", 0xFFF97316L, 25),
    SubjectTemplate("پیاده‌روی", "Walking", "walk", 0xFF10B981L, 30),
    SubjectTemplate("ژورنال‌نویسی", "Journaling", "journal", 0xFFEC4899L, 15),
    SubjectTemplate("آب نوشیدن", "Hydration", "water", 0xFF0EA5E9L, 15),
    SubjectTemplate("مرور و مطالعه", "Deep Review", "brain", 0xFFF59E0BL, 40),
  )
}

@Composable
fun CategoryLogo(
  category: CategoryEntity,
  size: Dp = 42.dp,
  filled: Boolean = false,
  modifier: Modifier = Modifier,
) {
  SubjectLogo(
    name = category.name,
    colorArgb = category.colorArgb,
    logoType = category.logoType,
    iconKey = category.iconKey,
    imagePath = category.imagePath,
    size = size,
    filled = filled,
    modifier = modifier,
  )
}

@Composable
fun HabitLogo(
  habit: HabitEntity,
  size: Dp = 42.dp,
  filled: Boolean = false,
  fillRatio: Float = 1f,
  modifier: Modifier = Modifier,
) {
  SubjectLogo(
    name = habit.name,
    colorArgb = habit.colorArgb,
    logoType = habit.logoType,
    iconKey = habit.iconKey,
    imagePath = habit.imagePath,
    size = size,
    filled = filled,
    fillRatio = fillRatio,
    modifier = modifier,
  )
}

@Composable
fun SubjectLogo(
  name: String,
  colorArgb: Long,
  logoType: SubjectLogoType,
  iconKey: String?,
  imagePath: String?,
  size: Dp = 42.dp,
  filled: Boolean = false,
  fillRatio: Float = 1f,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val baseColor = subjectColor(colorArgb, palette.isDark)
  val softBg = subjectSoftColor(colorArgb, palette.isDark)
  val shape = RoundedCornerShape((size.value * 0.30f).dp)
  val bg = if (filled) {
    baseColor.copy(alpha = (0.45f + 0.55f * fillRatio.coerceIn(0f, 1f)))
  } else {
    softBg
  }
  val borderColor = baseColor.copy(alpha = if (filled) 0.85f else 0.35f)
  val fg = if (filled && fillRatio >= 0.45f) onSubjectColor(baseColor) else baseColor

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(bg)
      .border(1.dp, borderColor, shape),
    contentAlignment = Alignment.Center,
  ) {
    when (logoType) {
      SubjectLogoType.IMAGE -> {
        val file = imagePath?.let(::File)
        if (file != null && file.exists()) {
          AsyncImage(
            model = file,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(shape),
          )
        } else {
          MonogramText(name = name, color = fg, size = size)
        }
      }
      SubjectLogoType.ICON -> {
        Icon(
          imageVector = CuratedSubjectIcons.vectorFor(iconKey),
          contentDescription = name,
          tint = fg,
          modifier = Modifier.size(size * 0.54f),
        )
      }
      SubjectLogoType.MONOGRAM -> MonogramText(name = name, color = fg, size = size)
    }
  }
}

@Composable
private fun MonogramText(name: String, color: Color, size: Dp) {
  val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
  Text(
    text = initial,
    style = MaterialTheme.typography.titleLarge.copy(
      fontWeight = FontWeight.Bold,
      fontSize = TextUnit(size.value * 0.42f, TextUnitType.Sp),
    ),
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Clip,
  )
}
