package com.example

import com.example.data.firebase.formatMaskedBdPhone
import com.example.data.firebase.normalizeBangladeshPhone
import com.example.data.prefs.AppLanguage
import com.example.ui.i18n.BanglaStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.localizeDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StartupCrashCheckTest {

    @Test
    fun appStringsAndAuthFlowLoadWithoutClassFormatError() {
        val en = EnglishStrings
        val bn = BanglaStrings
        assertTrue(en.appName.isNotBlank())
        assertTrue(bn.appName.isNotBlank())
        assertTrue(en.authFlow.step1Title.isNotBlank())
        assertTrue(bn.authFlow.step1Title.isNotBlank())
        assertEquals("৪৫", localizeDigits(45, AppLanguage.BANGLA))
        assertEquals("+8801712345678", normalizeBangladeshPhone("01712345678"))
        assertEquals("017XX-XXX678", formatMaskedBdPhone("01712345678"))
    }
}
