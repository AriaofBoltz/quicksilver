package com.quicksilver.launcher.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlin.math.cos
import kotlin.math.sin

private const val CAUSTICS_AGSL = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float uIntensity;
    uniform float2 uTargetDir;
    uniform float3 uDeepColor;
    uniform float3 uIceColor;

    half4 main(float2 fragCoord) {
        float minDim = max(min(uResolution.x, uResolution.y), 1.0);
        float2 uv = (fragCoord - 0.5 * uResolution) / minDim;

        // Subtle directional drift toward the highlighted radial slot
        float2 flow = uv - uTargetDir * (uTime * 0.16);

        float c = 0.0;
        float2 p = flow * 4.6;
        for (int i = 0; i < 3; i++) {
            float fi = float(i + 1);
            float t = uTime * (0.85 + fi * 0.24);
            p += float2(
                sin(p.y * 1.45 + t) * 0.52,
                cos(p.x * 1.45 - t * 0.9) * 0.52
            );
            float wave = abs(sin(p.x + sin(p.y + t)) + cos(p.y + cos(p.x - t)));
            c += 1.0 / max(wave * 3.1, 0.14);
        }

        float caustic = pow(clamp(c * 0.095, 0.0, 1.0), 2.15);

        // Soft spherical lens falloff inside the cobalt core
        float radial = length(uv);
        float lensMask = smoothstep(0.54, 0.14, radial);

        half3 deep = half3(uDeepColor);
        half3 ice = half3(uIceColor);
        half3 glint = half3(0.97, 0.98, 1.00);

        half3 col = mix(deep, ice, caustic);
        col = mix(col, glint, smoothstep(0.58, 0.96, caustic));

        float alpha = clamp(caustic * 0.90 * lensMask * uIntensity, 0.0, 1.0);
        return half4(col * alpha, alpha);
    }
"""

/**
 * Holds cached GPU shader resources (API 33+) so frame updates allocate zero objects.
 */
class CausticsHandle internal constructor(
    internal val shader: Any?
)

@Composable
fun rememberCausticsHandle(): CausticsHandle {
    return remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            CausticsHandle(CausticsApi33.createShader())
        } else {
            CausticsHandle(null)
        }
    }
}

/**
 * Draws animated liquid-cobalt water caustics inside a circular core region.
 * Uses GPU AGSL RuntimeShader on Android 13+ (API 33+) and a procedural Canvas
 * interference fallback on Android 10-12 (API 29-32).
 */
fun DrawScope.drawCoreCaustics(
    handle: CausticsHandle,
    timeSec: Float,
    intensity: Float,
    targetAngleRad: Float,
    radius: Float,
    center: Offset = Offset(size.width / 2f, size.height / 2f)
) {
    if (intensity <= 0.005f) return

    val dirX = cos(targetAngleRad)
    val dirY = sin(targetAngleRad)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && handle.shader != null) {
        CausticsApi33.draw(
            scope = this,
            shaderObj = handle.shader,
            timeSec = timeSec,
            intensity = intensity,
            dirX = dirX,
            dirY = dirY,
            deepColor = QuicksilverColors.CobaltPanel,
            iceColor = QuicksilverColors.CobaltSpecular,
            radius = radius,
            center = center
        )
    } else {
        drawProceduralCaustics(
            timeSec = timeSec,
            intensity = intensity,
            dirX = dirX,
            dirY = dirY,
            radius = radius,
            center = center
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object CausticsApi33 {
    fun createShader(): RuntimeShader = RuntimeShader(CAUSTICS_AGSL)

    fun draw(
        scope: DrawScope,
        shaderObj: Any,
        timeSec: Float,
        intensity: Float,
        dirX: Float,
        dirY: Float,
        deepColor: Color,
        iceColor: Color,
        radius: Float,
        center: Offset
    ) {
        val shader = shaderObj as RuntimeShader
        shader.setFloatUniform("uResolution", scope.size.width, scope.size.height)
        shader.setFloatUniform("uTime", timeSec)
        shader.setFloatUniform("uIntensity", intensity)
        shader.setFloatUniform("uTargetDir", dirX, dirY)
        shader.setFloatUniform("uDeepColor", deepColor.red, deepColor.green, deepColor.blue)
        shader.setFloatUniform("uIceColor", iceColor.red, iceColor.green, iceColor.blue)

        scope.drawCircle(
            brush = ShaderBrush(shader),
            radius = radius,
            center = center,
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * API 29-32 procedural Canvas fallback using drifting radial caustic lobes
 * and shimmering interference rings.
 */
private fun DrawScope.drawProceduralCaustics(
    timeSec: Float,
    intensity: Float,
    dirX: Float,
    dirY: Float,
    radius: Float,
    center: Offset
) {
    for (i in 0 until 3) {
        val phase = timeSec * (1.3f + i * 0.45f) + i * 2.094f
        val driftX = cos(phase) * radius * 0.28f + dirX * radius * 0.14f
        val driftY = sin(phase * 1.15f) * radius * 0.28f + dirY * radius * 0.14f
        val lobeCenter = Offset(center.x + driftX, center.y + driftY)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    QuicksilverColors.ChromeHighlight.copy(alpha = 0.42f * intensity),
                    QuicksilverColors.CobaltSpecular.copy(alpha = 0.30f * intensity),
                    Color.Transparent
                ),
                center = lobeCenter,
                radius = radius * 0.72f
            ),
            radius = radius,
            center = center,
            blendMode = BlendMode.Screen
        )
    }

    val pulse = 0.5f + 0.5f * sin(timeSec * 3.1f)
    drawCircle(
        color = QuicksilverColors.CobaltIce.copy(alpha = (0.18f + 0.18f * pulse) * intensity),
        radius = radius * (0.48f + 0.14f * pulse),
        center = center,
        style = Stroke(width = 2.dp.toPx()),
        blendMode = BlendMode.Screen
    )
}
