package com.example

import com.example.data.remote.SheetsUrlValidator
import com.example.ui.components.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun zero_rupiah_formats_cleanly() {
        assertEquals("Rp 0", formatRupiah(0L))
        assertEquals("+Rp 0", formatRupiah(0L, showPlusSign = true))
        assertEquals("-Rp 50.000", formatRupiah(-50_000L))
    }

    @Test
    fun sheets_url_validator_enforces_https_and_allowed_hosts() {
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
        assertTrue(
            SheetsUrlValidator.validateSpreadsheetId("1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms").isSuccess
        )
        assertTrue(
            SheetsUrlValidator.validateSpreadsheetId("../invalid").isFailure
        )
    }
}
