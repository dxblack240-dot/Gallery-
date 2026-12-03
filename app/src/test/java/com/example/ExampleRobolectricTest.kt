package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.GalleryPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches One Gallery`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("One Gallery", appName)
    }

    @Test
    fun `vault pin hashes and verifies securely`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GalleryPreferences(context)
        prefs.setVaultPin("2580")
        assertTrue(prefs.verifyVaultPin("2580"))
        assertFalse(prefs.verifyVaultPin("0000"))
        prefs.clearVaultPin()
    }
}
