package com.slatecalc.app.data.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.BrowserTab
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.FilterListSubscription
import com.slatecalc.app.domain.model.SecurityConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private const val KEYSTORE_ALIAS = "slatecalc_encrypted_store_key_v1"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val ENCRYPTED_FILE_NAME = "secure_store_v1.bin"
private const val PLAIN_PREFS_NAME = "calculator_plain_prefs"
private const val KEY_CALC_HISTORY = "calc_history_json"
private const val KEY_CALC_MEMORY = "calc_memory_register"
private const val EPHEMERAL_DIR_NAME = "ephemeral_sandbox"
private const val PBKDF2_ITERATIONS = 100_000
private const val PBKDF2_KEY_BITS = 256
private const val GCM_IV_LENGTH = 12
private const val GCM_TAG_BITS = 128

@Serializable
data class EncryptedPersistedState(
    val security: SecurityConfig = SecurityConfig(),
    val bookmarks: List<Bookmark> = emptyList(),
    val browserPrefs: BrowserPreferences = BrowserPreferences(),
    val allowlistedDomains: Set<String> = emptySet(),
    val subscriptions: List<FilterListSubscription> = emptyList(),
    val customRules: List<AdBlockRule> = emptyList(),
    val lifetimeBlockedCount: Long = 0L,
    val redirectsBlockedCount: Long = 0L,
)

data class PlainCalculatorState(
    val history: List<CalcHistoryEntry> = emptyList(),
    val memoryValue: String? = null,
)

/**
 * Production PBKDF2-HMAC-SHA256 salted PIN hasher. Never logs or stores plaintext PINs.
 */
object Pbkdf2PinHasher {
    fun generateSaltBase64(byteCount: Int = 16): String {
        val salt = ByteArray(byteCount)
        SecureRandom().nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.getEncoder().encodeToString(derived)
    }
}

/**
 * Strict three-tier storage repository:
 * 1. Encrypted Local Store (Android Keystore AES-256-GCM file)
 * 2. Volatile / Ephemeral Store (in-memory + private cache wiped on lock)
 * 3. Plain Local Store (calculator history & memory register only)
 */
class TieredStorageRepository(private val context: Context) {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    // --- Tier 2: Volatile / Ephemeral in-memory state ---
    private val volatileRequestHeaders = ConcurrentHashMap<String, Map<String, String>>()
    @Volatile
    private var volatileTabs: List<BrowserTab> = emptyList()
    @Volatile
    private var volatileDecoyTabs: List<BrowserTab> = emptyList()
    @Volatile
    private var volatileSessionBlockedCount: Int = 0

    private val encryptedFile: File
        get() = File(context.filesDir, ENCRYPTED_FILE_NAME)

    private val ephemeralDir: File
        get() = File(context.cacheDir, EPHEMERAL_DIR_NAME).apply { mkdirs() }

    private val plainPrefs by lazy {
        context.getSharedPreferences(PLAIN_PREFS_NAME, Context.MODE_PRIVATE)
    }

    // --- Tier 1: Encrypted Local Store ---

    suspend fun loadEncryptedState(): EncryptedPersistedState = withContext(Dispatchers.IO) {
        val file = encryptedFile
        if (!file.exists()) return@withContext EncryptedPersistedState()
        try {
            val raw = file.readBytes()
            val plain = decryptWithKeystore(raw)
            json.decodeFromString(EncryptedPersistedState.serializer(), plain)
        } catch (_: Exception) {
            EncryptedPersistedState()
        }
    }

    suspend fun saveEncryptedState(state: EncryptedPersistedState) = withContext(Dispatchers.IO) {
        try {
            val plain = json.encodeToString(EncryptedPersistedState.serializer(), state)
            val encrypted = encryptWithKeystore(plain)
            val tempFile = File(context.filesDir, "$ENCRYPTED_FILE_NAME.tmp")
            tempFile.writeBytes(encrypted)
            tempFile.renameTo(encryptedFile)
        } catch (_: Exception) {
            // Avoid crashing UI on transient keystore write issues.
        }
    }

    // --- Tier 2: Volatile / Ephemeral Store ---

    fun putVolatileRequestHeaders(streamUrl: String, headers: Map<String, String>) {
        volatileRequestHeaders[streamUrl] = headers
    }

    fun getVolatileRequestHeaders(streamUrl: String): Map<String, String> =
        volatileRequestHeaders[streamUrl].orEmpty()

    fun saveVolatileTabs(primaryTabs: List<BrowserTab>, decoyTabs: List<BrowserTab>) {
        volatileTabs = primaryTabs
        volatileDecoyTabs = decoyTabs
    }

    fun getVolatileSessionBlockedCount(): Int = volatileSessionBlockedCount

    fun incrementVolatileBlockedCount(): Int {
        volatileSessionBlockedCount += 1
        return volatileSessionBlockedCount
    }

    suspend fun wipeEphemeralStore(onWipeWebArtifacts: (() -> Unit)? = null) = withContext(Dispatchers.IO) {
        volatileRequestHeaders.clear()
        volatileTabs = emptyList()
        volatileDecoyTabs = emptyList()
        volatileSessionBlockedCount = 0

        try {
            val dir = ephemeralDir
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        } catch (_: Exception) {
            // Ignore cleanup failure for locked cache files.
        }

        onWipeWebArtifacts?.invoke()
    }

    // --- Tier 3: Plain Local Store (Calculator Only) ---

    fun loadPlainCalculatorState(): PlainCalculatorState {
        val rawHistory = plainPrefs.getString(KEY_CALC_HISTORY, null)
        val history = if (!rawHistory.isNullOrBlank()) {
            try {
                json.decodeFromString<List<CalcHistoryEntry>>(rawHistory)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val memory = plainPrefs.getString(KEY_CALC_MEMORY, null)
        return PlainCalculatorState(history = history, memoryValue = memory)
    }

    fun savePlainCalculatorState(history: List<CalcHistoryEntry>, memoryValue: String?) {
        plainPrefs.edit()
            .putString(KEY_CALC_HISTORY, json.encodeToString(history))
            .putString(KEY_CALC_MEMORY, memoryValue)
            .apply()
    }

    // --- Android Keystore AES-256-GCM Helpers ---

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptWithKeystore(plainText: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return ByteBuffer.allocate(4 + iv.size + encrypted.size)
            .putInt(iv.size)
            .put(iv)
            .put(encrypted)
            .array()
    }

    private fun decryptWithKeystore(payload: ByteArray): String {
        val buffer = ByteBuffer.wrap(payload)
        val ivLength = buffer.int
        require(ivLength in 12..16) { "Invalid IV length" }
        val iv = ByteArray(ivLength).also { buffer.get(it) }
        val cipherBytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    }
}
