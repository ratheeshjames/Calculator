package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.BackupPayload
import com.slatecalc.app.domain.model.FilterRuleAction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private const val ENVELOPE_FORMAT = "slate_encrypted_backup_v2"
private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
private const val PBKDF2_ITERATIONS = 100_000
private const val KEY_LENGTH_BITS = 256
private const val GCM_TAG_BITS = 128
private const val GCM_IV_BYTES = 12
private const val SALT_BYTES = 16

@Serializable
private data class EncryptedBackupEnvelope(
    val format: String = ENVELOPE_FORMAT,
    val schemaVersion: Int = BackupPayload.CURRENT_SCHEMA_VERSION,
    val saltBase64: String,
    val ivBase64: String,
    val cipherTextBase64: String,
)

sealed interface BackupDecodeResult {
    data class Success(val payload: BackupPayload) : BackupDecodeResult
    data class Error(val message: String) : BackupDecodeResult
}

private val backupJson = Json {
    encodeDefaults = true
    ignoreUnknownKeys = false
}

/**
 * Pure atomic encoder/decoder for `BackupPayload` (`schemaVersion = 2`) with optional
 * AES-256-GCM + PBKDF2 passphrase encryption. Rejects corrupt payloads before state mutation.
 */
object BackupCodec {

    fun encode(
        payload: BackupPayload,
        passphrase: String? = null,
    ): String {
        val validationError = validatePayload(payload)
        if (validationError != null) {
            throw IllegalArgumentException(validationError)
        }
        val plainJson = backupJson.encodeToString(BackupPayload.serializer(), payload)
        val cleanPassphrase = passphrase?.takeIf { it.isNotEmpty() } ?: return plainJson

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { random.nextBytes(it) }
        val key = deriveAesKey(cleanPassphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

        val encoder = Base64.getEncoder()
        val envelope = EncryptedBackupEnvelope(
            saltBase64 = encoder.encodeToString(salt),
            ivBase64 = encoder.encodeToString(iv),
            cipherTextBase64 = encoder.encodeToString(cipherBytes),
        )
        return backupJson.encodeToString(EncryptedBackupEnvelope.serializer(), envelope)
    }

    fun decodeAndValidate(
        rawJson: String,
        passphrase: String? = null,
    ): BackupDecodeResult {
        if (rawJson.isBlank()) {
            return BackupDecodeResult.Error("Backup file is empty.")
        }

        val plainJson = if (rawJson.contains(ENVELOPE_FORMAT)) {
            val cleanPassphrase = passphrase?.takeIf { it.isNotEmpty() }
                ?: return BackupDecodeResult.Error("A passphrase is required to decrypt this backup.")
            val envelope = try {
                backupJson.decodeFromString(EncryptedBackupEnvelope.serializer(), rawJson)
            } catch (_: Exception) {
                return BackupDecodeResult.Error("Encrypted backup envelope is corrupt.")
            }
            if (envelope.schemaVersion != BackupPayload.CURRENT_SCHEMA_VERSION) {
                return BackupDecodeResult.Error("Unsupported backup schema version.")
            }
            try {
                val decoder = Base64.getDecoder()
                val salt = decoder.decode(envelope.saltBase64)
                val iv = decoder.decode(envelope.ivBase64)
                val cipherBytes = decoder.decode(envelope.cipherTextBase64)
                val key = deriveAesKey(cleanPassphrase, salt)

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
            } catch (_: Exception) {
                return BackupDecodeResult.Error("Invalid passphrase or damaged encrypted backup.")
            }
        } else {
            rawJson
        }

        val payload = try {
            backupJson.decodeFromString(BackupPayload.serializer(), plainJson)
        } catch (_: Exception) {
            return BackupDecodeResult.Error("Backup JSON is malformed or does not match schema v2.")
        }

        val validationError = validatePayload(payload)
        if (validationError != null) {
            return BackupDecodeResult.Error(validationError)
        }
        return BackupDecodeResult.Success(payload)
    }

    fun validatePayload(payload: BackupPayload): String? {
        if (payload.schemaVersion != BackupPayload.CURRENT_SCHEMA_VERSION) {
            return "Unsupported backup schemaVersion: ${payload.schemaVersion}."
        }
        for (bookmark in payload.bookmarks) {
            val titleLen = bookmark.title.trim().length
            if (titleLen !in 1..120) {
                return "Bookmark title must be between 1 and 120 characters."
            }
            if (!isSafeHttpUrl(bookmark.url)) {
                return "Bookmark URL must use http:// or https://."
            }
        }
        for (sub in payload.subscriptions) {
            if (sub.name.isBlank()) {
                return "Subscription name cannot be blank."
            }
            if (!isSafeHttpUrl(sub.sourceUrl)) {
                return "Subscription source URL must use http:// or https://."
            }
        }
        for (rule in payload.customRules) {
            if (rule.action == FilterRuleAction.COSMETIC_HIDE && rule.cssSelector.isNullOrBlank()) {
                return "Cosmetic rule requires a non-empty CSS selector."
            }
            if (rule.action != FilterRuleAction.COSMETIC_HIDE && rule.pattern.isBlank()) {
                return "Network rule pattern cannot be blank."
            }
        }
        val template = payload.preferences.searchEngineTemplate
        if (!template.startsWith("https://") || !template.contains("{query}")) {
            return "Search engine template must use https:// and include {query}."
        }
        return null
    }

    private fun isSafeHttpUrl(url: String): Boolean {
        return try {
            val uri = URI(url.trim())
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
