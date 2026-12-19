## Summary
<!-- Briefly describe what changed and why. -->

## Type of Change
- [ ] Bug fix
- [ ] Feature
- [ ] UI / Motion polish
- [ ] Build / CI / Documentation

## Verification Checklist
- [ ] `./gradlew :app:testDebugUnitTest` passes
- [ ] `./gradlew :app:lintDebug` passes
- [ ] `./gradlew :app:assembleDebug` succeeds
- [ ] Pure domain core (`domain/core/`) remains free of Android/UI/network/disk imports
- [ ] Zero `TopAppBar` introduced; floating `SearchBar`, pill bottom bar, and `16dp` squircle Speed Dial FAB preserved
- [ ] Button/label text stays single-line (`maxLines = 1`, `softWrap = false`, `Modifier.wrapContentWidth()`)
- [ ] Directional icons use `Icons.AutoMirrored.Rounded.*`
- [ ] Strict white-labeling preserved (no company prefixes, trademarked brand names, or secrets committed)
