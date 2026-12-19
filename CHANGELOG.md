# Changelog

All notable changes to **Slate** (`com.slatecalc.app`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-12-18

### Added
- **Foundation & Design System:** Material 3 Expressive light/dark theming, dynamic color support, bundled geometric sans-serif typography with tabular numerals, pill buttons, 20dp–28dp rounded containers, and edge-to-edge `WindowInsets`.
- **Navigation Shell:** `ModalNavigationDrawer`, floating Material 3 `SearchBar` (zero `TopAppBar`), pill bottom `NavigationBar`, and `16dp` squircle Speed Dial FAB.
- **Calculator Decoy:** Standard and scientific Shunting-Yard evaluator with memory registers (`MC`/`MR`/`M+`/`M-`), FIFO history panel, auto-scaling tabular readout, and offline salted PBKDF2-HMAC-SHA256 primary/decoy PIN unlock routing.
- **Private Browser & Content Blocker:** Tab and bookmark isolation across primary and decoy sessions, omnibox resolution, find-in-page, desktop/mobile user-agent switching, request-level blocking with allowlist exceptions, popup/anti-redirect traps, cosmetic CSS hiding, third-party cookie blocking, Referer stripping, DNT/GPC headers, and sandboxed downloads.
- **Header-Aware Pro Media Player:** Non-DRM HLS/DASH/MP4/WEBM stream detection and normalized header handoff to Media3 ExoPlayer with gesture scrubbing/brightness/volume, live-stream speed lock, audio boost, resolution switching, Picture-in-Picture, and 403 in-page fallback.
- **Tiered Storage & Backup v2:** Android Keystore AES-256-GCM encrypted store, volatile session store wiped on lock, plain calculator store, and atomic `slate_encrypted_backup_v2` encrypted JSON export/import.
- **Motion, Masking & Assets:** Reduced-motion-aware spring choreography, instant snap-to-calculator lock, `FLAG_SECURE` app-switcher privacy overlay, glassmorphic adaptive launcher icon with monochrome layer, Core Splash Screen light/dark integration, and minimalist empty-state vector illustrations.
- **Production Packaging & CI/CD:** R8 minification and resource shrinking, tailored ProGuard rules, deterministic APK naming (`slate-v1.1.0-*.apk`), hardened GitHub Actions CI and Release workflows targeting API 37.0, SHA-256 checksums, and white-labeled repository documentation.

### Fixed
- Added public single-argument `Application` constructor to `AppViewModel` to prevent startup `NoSuchMethodException` crash under `AndroidViewModelFactory`.
- Refined `ShieldListsScreen` hero layout to prevent action pill crowding on narrow phone widths.
