package com.slatecalc.app

import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.domain.model.AppState
import com.slatecalc.app.domain.model.BackupPayload
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.SecurityLockReason
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelsUnitTest {

    @Test
    fun `default AppState matches initial contract`() {
        val state = AppState()
        assertEquals(AppMode.CALCULATOR, state.mode)
        assertEquals("0", state.calculator.displayResult)
        assertEquals(SecurityLockReason.APP_INIT, state.security.lastLockReason)
        assertEquals("https://duckduckgo.com/?q={query}", state.preferences.searchEngineTemplate)
        assertTrue(state.preferences.forceHttps)
        assertTrue(state.preferences.blockPopups)
        assertEquals(2, BackupPayload().schemaVersion)
    }

    @Test
    fun `BackupPayload round-trips through kotlinx serialization`() {
        val json = Json { encodeDefaults = true }
        val payload = BackupPayload(
            exportedAtEpochMs = 1_700_000_000_000L,
            whitelistedDomains = setOf("example.org"),
            preferences = BrowserPreferences(),
        )
        val encoded = json.encodeToString(BackupPayload.serializer(), payload)
        val decoded = json.decodeFromString(BackupPayload.serializer(), encoded)
        assertEquals(payload, decoded)
    }
}
