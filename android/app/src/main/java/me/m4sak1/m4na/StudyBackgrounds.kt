package me.m4sak1.m4na

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val ABSTRACT_SHADER_SRC = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 uColor0;
uniform float4 uColor1;
uniform float4 uColor2;
uniform float4 uColor3;
uniform float uIsGrain;

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float2 hash22(float2 p) {
    float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0));
    float aspect = uResolution.x / max(uResolution.y, 1.0);
    float2 p = float2(uv.x * aspect, uv.y);

    // Dithered coordinate jitter for genuine grainy color-boundary diffusion (no TV static flicker)
    if (uIsGrain > 0.5) {
        float2 rnd = hash22(fragCoord) - 0.5;
        p += rnd * 0.042;
    }

    // Slow organic orbital motion
    float2 c0 = float2(0.5 * aspect + 0.34 * sin(uTime * 0.18 + 0.4), 0.35 + 0.28 * cos(uTime * 0.15 + 1.2));
    float2 c1 = float2(0.5 * aspect + 0.38 * cos(uTime * 0.14 + 2.5), 0.65 + 0.26 * sin(uTime * 0.21 + 0.8));
    float2 c2 = float2(0.5 * aspect + 0.32 * sin(uTime * 0.24 + 4.1), 0.50 + 0.30 * cos(uTime * 0.17 + 3.3));
    float2 c3 = float2(0.5 * aspect + 0.40 * cos(uTime * 0.11 + 5.0), 0.25 + 0.32 * sin(uTime * 0.19 + 2.1));

    float w0 = exp(-2.8 * dot(p - c0, p - c0));
    float w1 = exp(-2.4 * dot(p - c1, p - c1));
    float w2 = exp(-3.0 * dot(p - c2, p - c2));
    float w3 = exp(-2.1 * dot(p - c3, p - c3));
    float sumW = w0 + w1 + w2 + w3 + 0.001;

    float3 col = (uColor0.rgb * w0 + uColor1.rgb * w1 + uColor2.rgb * w2 + uColor3.rgb * w3) / sumW;

    // Fine static paper-like micro-grain
    if (uIsGrain > 0.5) {
        float micro = (hash12(fragCoord * 0.85) - 0.5) * 0.055;
        col = clamp(col + micro, 0.0, 1.0);
    }
    return half4(half3(col), 1.0);
}
"""

@Composable
fun AnimatedAbstractBackground(
    preset: BackgroundPreset,
    modifier: Modifier = Modifier,
    seedOffset: Float = 0f
) {
    val c0 by animateColorAsState(Color(preset.colors[0]), tween(900), label = "bg0")
    val c1 by animateColorAsState(Color(preset.colors[1]), tween(900), label = "bg1")
    val c2 by animateColorAsState(Color(preset.colors[2]), tween(900), label = "bg2")
    val c3 by animateColorAsState(Color(preset.colors[3]), tween(900), label = "bg3")

    val randomPhase = remember { Random.nextFloat() * 40f + seedOffset }
    var elapsedSec by remember { mutableFloatStateOf(randomPhase) }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    elapsedSec += dt.coerceIn(0f, 0.05f)
                }
                lastNs = ns
            }
        }
    }

    val isGrain = preset.texture == BackgroundTexture.Grain

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(ABSTRACT_SHADER_SRC) }
        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uTime", elapsedSec)
                shader.setFloatUniform("uColor0", c0.red, c0.green, c0.blue, 1f)
                shader.setFloatUniform("uColor1", c1.red, c1.green, c1.blue, 1f)
                shader.setFloatUniform("uColor2", c2.red, c2.green, c2.blue, 1f)
                shader.setFloatUniform("uColor3", c3.red, c3.green, c3.blue, 1f)
                shader.setFloatUniform("uIsGrain", if (isGrain) 1f else 0f)
                drawRect(brush = ShaderBrush(shader))
            }
        }
    } else {
        val grainBrush = remember {
            val bmp = createFineGrainBitmap()
            val bs = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            ShaderBrush(bs)
        }
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = c3)
            val w = size.width
            val h = size.height
            val radius = maxOf(w, h) * 0.78f

            val blobs = listOf(
                c0 to Offset(
                    w * (0.5f + 0.34f * sin(elapsedSec * 0.18f + 0.4f)),
                    h * (0.35f + 0.28f * cos(elapsedSec * 0.15f + 1.2f))
                ),
                c1 to Offset(
                    w * (0.5f + 0.38f * cos(elapsedSec * 0.14f + 2.5f)),
                    h * (0.65f + 0.26f * sin(elapsedSec * 0.21f + 0.8f))
                ),
                c2 to Offset(
                    w * (0.5f + 0.32f * sin(elapsedSec * 0.24f + 4.1f)),
                    h * (0.50f + 0.30f * cos(elapsedSec * 0.17f + 3.3f))
                )
            )

            for ((color, center) in blobs) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.88f), color.copy(alpha = 0f)),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            if (isGrain) {
                drawRect(
                    brush = grainBrush,
                    alpha = 0.08f,
                    blendMode = BlendMode.Overlay
                )
            }
        }
    }
}

private fun createFineGrainBitmap(): Bitmap {
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val rng = Random(42)
    val pixels = IntArray(size * size)
    for (i in pixels.indices) {
        val v = rng.nextInt(96, 160)
        pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp
}
