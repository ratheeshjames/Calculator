# Contributing to Slate

Thank you for contributing to **Slate** (`com.slatecalc.app`). Please keep contributions focused, minimal, well-tested, and aligned with our white-labeling and privacy guarantees.

## Development Workflow

1. Fork the repository and create a branch from `main`.
2. Make focused changes following existing architecture boundaries:
   - Keep pure domain logic inside `app/src/main/java/com/slatecalc/app/domain/core/` with **zero** Android, UI, network, or disk imports.
   - Keep UI 100% Jetpack Compose with Material 3 tokens and `StateFlow`-backed MVVM.
   - Preserve the neutral `Calculator` launcher identity and avoid trademarked brand names or company prefixes anywhere in code, resources, or docs.
3. Verify your changes locally before opening a pull request:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:lintDebug
   ./gradlew :app:assembleDebug
   ```

## UI & Accessibility Checklist

- Floating Material 3 `SearchBar` only (do not introduce `TopAppBar`).
- Generous whitespace, 20dp–28dp container radii, pill buttons, and `16dp` squircle Speed Dial FAB.
- Single-line button/label text (`maxLines = 1`, `softWrap = false`, `Modifier.wrapContentWidth()`).
- Edge-to-edge `WindowInsets` and minimum `48.dp` interactive touch targets.
- Use `Icons.AutoMirrored.Rounded.*` for directional icons.
- Include meaningful `contentDescription` values on non-decorative icons and `Modifier.testTag(...)` on primary interactive controls.

## Security & Secrets

- Never commit keystores (`*.jks`, `*.keystore`, `*.p12`), `keystore.properties`, `.env`, or `local.properties`.
- Report security issues privately according to [SECURITY.md](SECURITY.md).
