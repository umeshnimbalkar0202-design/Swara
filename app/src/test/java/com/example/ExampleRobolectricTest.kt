package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SwaraAiBrain
import com.example.security.OwnerSecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 33])
class ExampleRobolectricTest {

    @Test
    fun `app name matches SWARA`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SWARA", appName)
    }

    @Test
    fun `owner pin hashing uses unique salt and verifies accurately`() {
        val first = OwnerSecurityManager.hashPin("2468")
        val second = OwnerSecurityManager.hashPin("2468")

        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)
        assertTrue(OwnerSecurityManager.verifyPin("2468", first.hashBase64, first.saltBase64))
        assertFalse(OwnerSecurityManager.verifyPin("1357", first.hashBase64, first.saltBase64))
        assertFalse(OwnerSecurityManager.verifyPin("", first.hashBase64, first.saltBase64))
    }

    @Test
    fun `ai brain strips tone and action directives cleanly`() {
        val brain = SwaraAiBrain()
        val raw = "Opening YouTube for you, Creator.\n[TONE: Warm]\n[ACTION: OPEN_YOUTUBE | query=lo-fi]"
        assertEquals("Opening YouTube for you, Creator.", brain.stripMetadataTags(raw))
    }
}
