package com.slatecalc.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read neutral app_name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
        assertEquals("Calculator", appName)
    }

    @Test
    fun `MainActivity launches cleanly without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
            .setup()
        ShadowLooper.shadowMainLooper().idle()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun `fresh install enables onboarding and saving pin clears it after completion`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.slatecalc.app.ui.viewmodel.AppViewModel(app)
        val deadline = System.currentTimeMillis() + 3000L
        while (!vm.auxState.value.isHydrated && System.currentTimeMillis() < deadline) {
            ShadowLooper.shadowMainLooper().idle()
            Thread.sleep(20L)
        }
        assertTrue("Expected ViewModel to hydrate", vm.auxState.value.isHydrated)
        assertTrue("Expected fresh install to show onboarding", vm.auxState.value.showOnboarding)

        vm.savePins("1234", null)
        assertTrue("Expected PIN configured", vm.appState.value.security.isPasscodeConfigured)
        assertTrue("Expected onboarding ready step to stay visible until dismissed", vm.auxState.value.showOnboarding)

        vm.completeOnboarding()
        assertEquals(false, vm.auxState.value.showOnboarding)
    }
}
