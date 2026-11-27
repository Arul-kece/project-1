package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.SheetsUrlValidator
import com.example.ui.components.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Arus Kas`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Arus Kas", appName)
    }

    @Test
    fun `zero rupiah formats cleanly`() {
        assertEquals("Rp 0", formatRupiah(0L))
        assertEquals("+Rp 0", formatRupiah(0L, showPlusSign = true))
    }

    @Test
    fun `sheets url validator enforces https and google script host`() {
        assertTrue(
            SheetsUrlValidator.validateAppsScriptUrl(
                "https://script.google.com/macros/s/AKfycbx1234567890/exec"
            ).isSuccess
        )
        assertTrue(
            SheetsUrlValidator.validateAppsScriptUrl(
                "http://script.google.com/macros/s/AKfycbx1234567890/exec"
            ).isFailure
        )
        assertTrue(
            SheetsUrlValidator.validateAppsScriptUrl(
                "https://127.0.0.1/macros/s/test/exec"
            ).isFailure
        )
    }
}
