# Slate

**Slate** (`com.slatecalc.app`) is a native Kotlin and Jetpack Compose Android application that presents as a minimalist **Calculator** on the home screen while discreetly housing an offline-decoy-gated private web browser, multi-layer content blocker, and header-aware streaming video player.

## Highlights

- **Stealth Calculator Decoy:** Opens as a clean standard and scientific calculator (`Calculator` launcher label) with a glassmorphic adaptive icon, memory registers, FIFO history, and zero network activity while locked.
- **Dual-PIN Offline Routing:** Salted PBKDF2-HMAC-SHA256 PIN verification runs strictly offline. A primary PIN opens the private workspace; an optional decoy PIN opens an isolated guest session with separate tabs and bookmarks.
- **Multi-Layer Content Blocking:** Request-level interception (`shouldInterceptRequest`) with block/allowlist precedence, popup and cross-origin redirect guardrails, cosmetic CSS element hiding, optional third-party cookie blocking, Referer stripping, and DNT/GPC headers.
- **Header-Aware Pro Media Player:** Detects non-encrypted HLS, DASH, MP4, and WEBM streams, forwards normalized playback headers into Media3 ExoPlayer, and provides vertical brightness/volume gestures, horizontal seek, playback speed (locked to `1.0x` for live streams), audio boost, resolution selection, and Picture-in-Picture.
- **Instant Lock & Privacy Masking:** Manual quick-lock, background timeout lock, optional accelerometer panic shake, and `FLAG_SECURE` + app-switcher masking snap back immediately to `0` on the calculator screen.

## Architecture

- **UI:** 100% Jetpack Compose with Material 3 Expressive design tokens, floating `SearchBar` (zero `TopAppBar`), pill bottom `NavigationBar`, `16dp` squircle Speed Dial FAB, bundled geometric sans-serif typography with tabular numerals, and edge-to-edge `WindowInsets`.
- **State:** Unidirectional MVVM via `AppViewModel` exposing `StateFlow`.
- **Pure Domain Core (`domain/core/`):** Zero Android, UI, network, or disk dependencies (`ArithmeticEvaluator`, `SecurityPinEngine`, `OmniboxResolver`, `ContentBlockerEngine`, `MediaClassifier`, `PlayerGestureMath`, `BackupCodec`).

## Storage & Privacy Tiers

1. **Encrypted Local Store:** Security configuration, bookmarks, allowlisted domains, subscriptions, custom rules, and preferences encrypted with AES-256-GCM using an Android Keystore key (`secure_store_v1.bin`).
2. **Volatile / Ephemeral Store:** Captured playback headers, active tab lists, session block counters, and sandbox cache wiped on lock when session wiping is enabled.
3. **Plain Local Store:** Calculator history and memory register only (`calculator_plain_prefs`).

## Explicit Out-of-Scope Boundaries

- **No Cloud Sync:** Browsing history, tabs, bookmarks, cookies, PIN hashes, and credentials are never uploaded or synced to any cloud backend.
- **No DRM Bypass:** Encrypted/DRM-protected streaming schemes are strictly unsupported and are never decrypted or bypassed. Streams returning `403 Forbidden` gracefully fall back to in-page playback.
- **Offline-Only Unlock Evaluation:** Calculator evaluation and primary/decoy PIN hashing execute entirely on-device with no external validation calls.

## Encrypted Backup Portability (Schema v2)

Export and import backups via **Backup & Restore** (`slate_encrypted_backup_v2` JSON envelope):

- Includes bookmarks, custom rules, filter subscriptions, allowlisted domains, and browser preferences (`schemaVersion = 2`).
- Supports optional passphrase encryption using PBKDF2-HMAC-SHA256 (100,000 iterations, 16-byte random salt) and AES-256-GCM (128-bit tag, 12-byte random IV).
- Imports are **atomic**: malformed, tampered, or incompatible files are rejected before any live state is modified.

## Local Build & Verification

### Requirements
- JDK 21
- Android SDK `platforms;android-37.0` and `build-tools;37.0.0`

### Common Commands

```bash
# Run unit & acceptance tests (plus Robolectric startup verification)
./gradlew :app:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Build debug APK (app/build/outputs/apk/debug/slate-v1.1.0-debug.apk)
./gradlew :app:assembleDebug

# Build R8-minified, signed release APK (app/build/outputs/apk/release/slate-v1.1.0-release.apk)
./gradlew :app:assembleRelease
```

### Local Signing Configuration

Provide release signing credentials via environment variables or a gitignored `keystore.properties` file in the repository root:

```properties
storeFile=/path/to/your-release.jks
storePassword=your-identical-pkcs12-password
keyAlias=upload
keyPassword=your-identical-pkcs12-password
```

Environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) take precedence over `keystore.properties`.

## GitHub Actions CI & Release Signing

Configure the following repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Purpose |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded PKCS12 release keystore |
| `RELEASE_STORE_PASSWORD` | Release keystore password |
| `RELEASE_KEY_ALIAS` | Key alias (defaults to `upload`) |
| `RELEASE_KEY_PASSWORD` | Key password (must match store password for PKCS12) |
| `DEBUG_KEYSTORE_BASE64` | Optional base64-encoded debug keystore for consistent CI signatures |

### Ephemeral Keystore Upgrade Trade-Off

If release signing secrets are not configured, `.github/workflows/release.yml` generates a fresh **ephemeral PKCS12 keystore** for that run and emits a workflow warning. Because Android enforces signature continuity:

- An APK signed with a new ephemeral key **cannot upgrade-install** over an existing installation signed with a different key.
- Users must uninstall the previous build first, which **erases encrypted local storage**.
- Always export an **encrypted v2 JSON backup** before uninstalling if you intend to preserve bookmarks, rules, subscriptions, and preferences.

## License

Released under the [MIT License](LICENSE).
