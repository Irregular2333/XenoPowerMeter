package com.haooz.nexioui.overlaydialog

import kotlin.test.Test
import kotlin.test.assertContains

class DialogGlassShaderTest {
    @Test
    fun fallbackShaderCanBeBuiltForCurrentSoftGlass() {
        val shader = DialogGlassShaderWithFallback

        assertContains(shader, "uDialogBackdropFallback")
        assertContains(shader, "s += fallback * (1.0 - s.a);")
    }
}
