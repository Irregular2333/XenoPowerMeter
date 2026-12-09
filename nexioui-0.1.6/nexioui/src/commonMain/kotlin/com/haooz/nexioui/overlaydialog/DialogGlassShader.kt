package com.haooz.nexioui.overlaydialog

import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER

/**
 * Android can crop a RenderEffect's child input while the panel moves offscreen. Filling the
 * recorded canvas does not cover transparent samples introduced after recording. Composite the
 * optional page color at every final shader lookup, before unpremultiplication and material tint.
 *
 * Keep the upstream optics and geometry; verify the two extension points so a SoftGlass update
 * cannot silently disable the fallback. The normal shader is still used when no color is supplied.
 */
internal val DialogGlassShaderWithFallback: String by lazy {
    SOFT_GLASS_LIVE_SHADER
        .replaceShaderSection(
            "uniform shader content;",
            """
            uniform shader content;
            layout(color) uniform float4 uDialogBackdropFallback;
            uniform float uDialogBackdropFallbackAlpha;
            """.trimIndent(),
        )
        .replaceShaderSection(
            "float4 s = content.eval(clamp(p, float2(0.5), uSize - 0.5));",
            """
            float4 s = content.eval(clamp(p, float2(0.5), uSize - 0.5));
            float4 fallback = float4(
                uDialogBackdropFallback.rgb * uDialogBackdropFallbackAlpha,
                uDialogBackdropFallbackAlpha
            );
            s += fallback * (1.0 - s.a);
            """.trimIndent(),
        )
}

private fun String.replaceShaderSection(old: String, new: String): String {
    val start = indexOf(old)
    check(start >= 0 && indexOf(old, start + old.length) < 0) {
        "SoftGlass dialog shader extension point changed: $old"
    }
    return replaceRange(start, start + old.length, new)
}
