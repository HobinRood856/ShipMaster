<p align="center">
  <img src="docs/logo-dark.png" alt="ShipMaster Logo" width="128" />
</p>

<h1 align="center">ShipMaster · ناخدا</h1>

<p align="center">
  <strong>Take the helm of your life! · سکان زندگیتو به دست بگیر!</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.3.0-09090B?style=flat-square" alt="Version" />
  <img src="https://img.shields.io/badge/license-MIT-09090B?style=flat-square" alt="MIT License" />
  <img src="https://img.shields.io/badge/platform-Android%208.0%2B-09090B?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/language-Kotlin%20%2F%20Compose-09090B?style=flat-square" alt="Kotlin / Jetpack Compose" />
</p>

<p align="center">
  <a href="https://t.me/hobin_rood">Telegram (@hobin_rood)</a> ·
  <a href="https://github.com/HobinRood856">GitHub (HobinRood856)</a>
</p>

---

**ShipMaster (ناخدا)** unifies time tracking, task & sub-todo management, habit tracking, and Plan-vs-Actual time blocking into a single minimalist **Black & White** Android app (with pure OLED dark mode), where **every subject carries its own color** across tasks, timers, planner blocks, charts, and heatmaps.

Built by **Hobin Rood** (هابین رود).

## ✨ Features

- **ShipPlanner** — Day (Plan / Compare side-by-side / Actual timeline), Week (7-day grid), and Month (Jalali calendar) scheduling. Link blocks to Sub-todos, Todos, Habits, or Standalone activities (like Lunch).
- **Split-Time Review** — Quickly review every planned block as *Done*, *Partial / Split* (allocate minutes to the plan and log what happened in the rest of the slot), *Missed*, or *Replaced*.
- **Focus Timers** — Multi-concurrent per-subject timers with foreground notification, optional sub-todo target with live progress against `estimatedMinutes`, and automatic sync to the Planner Actual timeline.
- **Unified Tasks & Subjects** — ShipTime *Jobs* and ShipToDo *Categories* merge into colored **Subjects** (icon, monogram, or gallery image). Sub-todos support optional estimated minutes showing both planned % and actual %.
- **Habits** — Daily check-in with proportional color shading, streaks, custom minutes, and optional link to a Subject.
- **Reports & Export** — Plan-vs-Actual adherence score, dual comparison bars, missed-block reflection log, Jalali CSV & multi-sheet XLSX export, and Weekly / Monthly / Yearly heatmaps.
- **10 Responsive Home Screen Widgets** — Built with Jetpack Glance (`SizeMode.Exact`) and dynamic `WidgetTypography` scaling so text and charts stay crisp and large when resized.
- **Bilingual First-Run & Animated Intro** — Short steering-wheel intro animation followed by a bilingual English / فارسی language picker on first install.

## 🛠 Tech Stack

- **Kotlin** 2.5.0 · **Jetpack Compose** (BOM 2026.03.01, Material 3)
- **Room** 2.8.5 + **DataStore Preferences** 1.3.0
- **Jetpack Glance** 1.2.0 (AppWidgets)
- **Coil** 3.7.0 (custom image logos)
- **Gradle** 9.6.0 · **AGP** 9.5.3 · `compileSdk 37` · `minSdk 26` · `targetSdk 36`

## 🏷 Versioning

This project uses [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`). Current release: **`v1.3.0`** (`versionCode = 5`, `versionName = "1.3.0"` in `app/build.gradle.kts`). See [CHANGELOG.md](CHANGELOG.md).

## 🚀 Build & Test

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

## فارسی — ناخدا

**ناخدا (ShipMaster)** یک اپلیکیشن جامع، شیک و مینیمال با تم سیاه‌وسفید برای مدیریت زمان، کارها، عادت‌ها و برنامه‌ریزی روزانه/هفتگی/ماهانه است:
- **تلفیق کامل ShipTime، ShipToDo و ShipHabbit** با یک سیستم رنگی واحد (هر موضوع یک رنگ اختصاصی دارد)
- **پلنر هوشمند** با قابلیت مقایسه **پلن در برابر اتفاقی که افتاده** و تقسیم زمان بین دو فعالیت
- **زمان تخمینی اختیاری برای زیرتودوها** و نمایش درصد پلن‌شده و انجام‌شده
- **۱۰ ویجت واکنش‌گرا** با فونت‌های بزرگ و خوانا هنگام تغییر اندازه
- **اینترو انیمیشنی سکان کشتی** و انتخاب زبان انگلیسی/فارسی در اولین اجرا

## 🤝 Contributing & License

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

Released under the [MIT License](LICENSE) © 2026 **Hobin Rood**.

---

Made with focus by **Hobin Rood (هابین رود)** · [t.me/hobin_rood](https://t.me/hobin_rood) · [github.com/HobinRood856](https://github.com/HobinRood856)
