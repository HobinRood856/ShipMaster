# Changelog

All notable changes to **ShipMaster (ناخدا)** follow [Semantic Versioning](https://semver.org/).

## [1.4.0] - 2026-12-31

### Added
- **Liquid Glass Design Style**: Added `ThemeStyle` (`MINIMAL` / `LIQUID_GLASS`) decoupled from Light/Dark mode so every theme works cleanly in both appearances while keeping subject colors vibrant and consistent.
- **Ambient Liquid Backdrop & Glass Surfaces (`ShipMasterGlass.kt`)**: Slowly drifting radial aura mesh (hardware blur on Android 12+, smooth gradients on API 26–30), diagonal specular rim borders, top-edge inner reflection glints, and `GlassAwareCard` across Planner, Timer, Tasks, Habits, Reports, and Settings.
- **Floating Glass Capsule Dock**: Rounded floating bottom navigation dock in Liquid Glass mode with balanced smoked/icy backing so scrolling content dims gracefully underneath.
- **Live Style Preview Picker**: Side-by-side miniature live preview cards for **Minimal** and **Liquid Glass** in Settings.
- **Liquid Glass Previews**: Added `LiquidGlassPreviews.kt` (`app/src/debug/`) and 3 curated preview screenshots in `docs/screenshots/`.

### Fixed
- Eliminated timeline divider bleed-through inside translucent Planner chips in Dark Liquid Glass mode.
- Cleaned up a minor Kotlin safe-call warning in `CoachMarkTutorial.kt`.

## [1.3.0] - 2026-12-31

### Added
- **Shared Motion Toolkit (`ShipMasterMotion.kt`)**: Added `ShipMasterEaseOut`, tactile `bounceClick`, breathing `PulsingLiveDot`, and `AnimatedCapsuleProgressBar` (preview-safe).
- **Smooth Main Navigation & Settings Transitions**: Directional RTL/LTR-aware horizontal drift + fade + subtle scale transitions between the 5 main tabs, vertical slide/fade for Settings, and spring-expanding bottom bar pills with icon bounce.
- **Sliding Segment Bars & Animated Charts**: Spring-gliding capsule indicator on `MonochromePillSegmentBar` (RTL/LTR accurate) and smooth grow-in animations for `CapsuleBarChartCard` and `DualComparisonBarRow`.
- **Interactive Micro-Animations**: Live pulsing border/dot on running timers, smooth Planner mode switching, spring check-in pops + `animateContentSize` + `animateItem` on Tasks and Habits, and animated adherence percentage updates in Reports.

## [1.2.0] - 2026-12-31

### Added
- **Custom Jalali Date & Time Picker**: Pick any specific Jalali date (with Gregorian subtitle) and optional time-of-day when creating or editing tasks.
- **Task Notification Reminders**: Enable notification reminders with preset offsets (at due time, 10m, 30m, 1h, or 1d before) and a real per-channel **Play Sound** toggle (`task_reminders_sound` / `task_reminders_silent`).
- **Interactive Notification Actions**: Mark tasks as Done or Snooze 10 minutes straight from the notification shade.
- **Reboot Persistence & Security**: Isolated internal `TaskReminderReceiver` (`exported="false"`) and dedicated `ReminderBootReceiver` for `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`.
- **Safe Room v2 Migration**: Added explicit `MIGRATION_1_2` so existing user data is preserved when upgrading.
- **Unit Tests**: Added `ReminderTimeCalculatorTest` (3 new tests, 11/11 passing).

## [1.1.0] - 2026-12-31

### Added
- **Interactive Spotlight Tutorial**: First-run 7-step monochrome coach-mark walkthrough covering Planner, Compare mode, Focus Timer, Tasks/Subjects, Habits, and Reports with smooth cutout morphing, pointer arrow, RTL/LTR awareness, and Android Back support.
- **Replay Guide in Settings**: Added an in-app button under Settings to replay the interactive walkthrough anytime.
- **Store Screenshots & Debug Previews**: Added `StoreScreenshotPreviews` and `TutorialPreviews` (`app/src/debug/`) plus 8 curated store/tutorial screenshots in `docs/screenshots/`.

### Fixed
- Fixed heavy gray today-column highlight in Planner weekly grid (Light mode).
- Prevented label truncation on the "Partial" metric pill in Reports Compare view.

## [1.0.1] - 2026-12-27

### Fixed
- Centered the **ShipMaster (ناخدا)** helm wheel logo across adaptive launcher icons, legacy mipmaps, in-app mark, and README previews (removed edge-pixel offset artifact and aligned scale with sibling Ship apps).
- Replaced deprecated `Icons.Outlined.Send` with `Icons.AutoMirrored.Outlined.Send` in Settings.

## [1.0.0] - 2026-12-27

### Added
- **ShipPlanner**: Daily (Plan / Compare / Actual side-by-side timeline), Weekly (7-day Saturday–Friday grid), and Monthly (Jalali heatmap calendar) planner supporting Sub-todos, Todos, Habits, and Standalone blocks.
- **Plan vs Actual Review & Time Splitting**: Mark blocks as Done, Partial/Split (split a time slot between planned work and another activity or distraction), Missed, or Replaced with reflection notes.
- **Focus Timer (ShipTime)**: Multi-concurrent subject timers with Foreground Service notification, live sub-todo progress against optional estimated duration, and auto-sync into the Planner Actual timeline.
- **Tasks & Subjects (ShipToDo)**: Unified Subject/Category model (Job + Category) with custom colors, icon/monogram/image logos, Todos, and Sub-todos with optional `estimatedMinutes`.
- **Habits (ShipHabbit)**: Daily check-in with proportional color intensity, streaks, minutes logging, notes, and optional Subject link.
- **Reports Studio**: Plan vs Actual adherence score & dual subject comparison bars, daily adherence trend, Time entries + Jalali CSV/XLSX export, and Weekly/Monthly/Yearly heatmaps.
- **10 Responsive Glance Widgets**: Dynamic `WidgetTypography` scaling so fonts, timers, and charts grow larger and stay crisp at every resize span.
- **Brand Identity & First-Run Experience**: ShipMaster / ناخدا helm wheel logo, animated steering intro (~1.65s), bilingual first-run language picker (English / فارسی), and Hobin Rood contact card in Settings.
- **Open-Source Readiness**: MIT License, `CONTRIBUTING.md`, GitHub issue templates, and GitHub Actions CI workflow.
