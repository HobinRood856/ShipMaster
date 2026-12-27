# Contributing to ShipMaster (ناخدا)

Thank you for your interest in contributing to **ShipMaster**! 🚢

## How to Contribute

1. **Fork** the repository on GitHub.
2. **Create a branch** for your change:
   ```bash
   git checkout -b feat/your-feature-name
   ```
3. **Make your changes** while preserving:
   - Strictly monochrome Black & White UI chrome (only subject/category and habit items carry their assigned colors).
   - Both **English (LTR)** and **Persian (RTL)** strings in `ShipMasterStrings.kt`.
   - Dynamic widget typography scaling via `WidgetTypography.fromSize(LocalSize.current)`.
4. **Verify locally**:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
5. **Commit using Conventional Commits** (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`) and open a **Pull Request**.

## Reporting Bugs or Suggesting Features

Open an issue on GitHub using the provided templates, or reach out on Telegram: [@hobin_rood](https://t.me/hobin_rood).
