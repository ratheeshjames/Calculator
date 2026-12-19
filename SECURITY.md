# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| `1.1.x` | Yes |
| `< 1.1.0` | No |

## Reporting a Vulnerability

Please do **not** open a public issue for security vulnerabilities.

Instead, report suspected vulnerabilities privately through the repository's **Security → Advisories → Report a vulnerability** flow with:

- Affected version and Android API level
- Steps to reproduce or a minimal proof of concept
- Expected vs. actual security boundary behavior

You can expect an acknowledgment within 72 hours and a coordinated fix plan for verified issues.

## Threat Model & Security Boundaries

### What Slate Protects Against
- **Casual Device Inspection:** Opens to a functional standard/scientific calculator (`Calculator`) with instant zero-delay return on manual lock, background timeout, or optional panic shake.
- **Credential Exposure at Rest:** Primary and decoy PINs are never stored in plaintext. They are salted with 16 random bytes and hashed using PBKDF2-HMAC-SHA256 (100,000 iterations, 256-bit key).
- **Sensitive State Persistence:** Bookmarks, filter subscriptions, custom rules, allowlists, security configuration, and browser preferences are stored in an AES-256-GCM encrypted file keyed by Android Keystore (`secure_store_v1.bin`).
- **App-Switcher Leakage:** When unlocked, `FLAG_SECURE` and an opaque calculator privacy overlay mask snapshots in the recent-apps switcher when enabled.
- **Backup Integrity:** Exported backups (`slate_encrypted_backup_v2`) support optional passphrase encryption (PBKDF2-HMAC-SHA256 + AES-256-GCM) and validate schema integrity atomically before applying changes.
- **Session Residue:** When lock-time wiping is enabled, volatile headers, tabs, cookies, WebView cache, and ephemeral sandbox cache are cleared on lock.

### Explicit Limitations (Out of Scope)
- **Rooted / Compromised OS:** Device-level root access, memory scraping, or malicious accessibility/screen-recording services can bypass `FLAG_SECURE` and inspect runtime state.
- **Physical Key Extraction / Weak PINs:** Short numeric PINs have low entropy against offline brute-force if an attacker extracts the encrypted store and device hardware context.
- **Calculator Decoy Forensics:** Plain calculator history and memory registers are intentionally stored in unencrypted `SharedPreferences` (`calculator_plain_prefs`) to mirror a standard calculator utility.
- **Network-Level Observation:** Slate blocks trackers and strips headers where configured, but does not replace a VPN or Tor for IP-level anonymity.
- **DRM Content:** Protected DRM schemes are unsupported and never bypassed.
