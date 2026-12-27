# Changelog

All notable changes to **ShipMaster (ناخدا)** follow [Semantic Versioning](https://semver.org/).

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
