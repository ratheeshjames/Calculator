package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.SecurityConfig
import java.nio.charset.StandardCharsets

enum class UnlockAction {
    UNLOCK_PRIMARY,
    UNLOCK_DECOY,
    CALCULATE,
}

typealias SaltedPinHasher = (pin: String, salt: String) -> String

/**
 * Pure PIN evaluation engine with constant-time hash comparison and zero Android imports.
 * Never logs or persists raw PIN strings.
 */
fun evaluateInputOrUnlock(
    buffer: String,
    security: SecurityConfig,
    hasher: SaltedPinHasher,
): UnlockAction {
    if (!security.isPasscodeConfigured) return UnlockAction.CALCULATE
    val salt = security.pinSalt ?: return UnlockAction.CALCULATE

    val cleaned = buffer.trim().removeSuffix("=").trim()
    if (cleaned.length !in 4..12 || !cleaned.all { it.isDigit() }) {
        return UnlockAction.CALCULATE
    }

    val candidateHash = hasher(cleaned, salt)

    val primaryHash = security.primaryPinHash
    if (primaryHash != null && constantTimeEquals(candidateHash, primaryHash)) {
        return UnlockAction.UNLOCK_PRIMARY
    }

    val decoyHash = security.decoyPinHash
    if (decoyHash != null && constantTimeEquals(candidateHash, decoyHash)) {
        return UnlockAction.UNLOCK_DECOY
    }

    return UnlockAction.CALCULATE
}

/**
 * Constant-time byte array comparison to mitigate timing side channels.
 */
fun constantTimeEquals(a: String, b: String): Boolean {
    val bytesA = a.toByteArray(StandardCharsets.UTF_8)
    val bytesB = b.toByteArray(StandardCharsets.UTF_8)
    if (bytesA.size != bytesB.size) {
        var diff = bytesA.size xor bytesB.size
        val maxLen = maxOf(bytesA.size, bytesB.size)
        for (i in 0 until maxLen) {
            val ba = if (i < bytesA.size) bytesA[i].toInt() else 0
            val bb = if (i < bytesB.size) bytesB[i].toInt() else 0
            diff = diff or (ba xor bb)
        }
        return diff == 0
    }
    var diff = 0
    for (i in bytesA.indices) {
        diff = diff or (bytesA[i].toInt() xor bytesB[i].toInt())
    }
    return diff == 0
}
