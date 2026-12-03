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

float blobMask(float2 p, float2 center, float2 scale, float radius, float softness) {
    float2 d = (p - center) * scale;
    float dist = length(d);
    return 1.0 - smoothstep(radius - softness, radius + softness, dist);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0));
    float aspect = uResolution.x / max(uResolution.y, 1.0);
    float2 p = float2(uv.x * aspect, uv.y);

    // Base color stays pure and vivid (no muddy averaging)
    float3 col = uColor0.rgb;

    float2 c1 = float2(0.50 * aspect + 0.32 * cos(uTime * 0.15 + 1.1), 0.22 + 0.18 * sin(uTime * 0.19 + 0.4));
    float2 c2 = float2(0.50 * aspect + 0.36 * sin(uTime * 0.18 + 2.4), 0.68 + 0.20 * cos(uTime * 0.14 + 1.7));
    float2 c3 = float2(0.50 * aspect + 0.30 * cos(uTime * 0.21 + 4.0), 0.46 + 0.24 * sin(uTime * 0.16 + 3.1));

    float softness = uIsGrain > 0.5 ? 0.26 : 0.42;
    float m1 = blobMask(p, c1, float2(1.0, 1.25), 0.46, softness);
    float m2 = blobMask(p, c2, float2(0.85, 1.35), 0.48, softness);
    float m3 = blobMask(p, c3, float2(1.15, 0.90), 0.36, softness);

    float grain = hash12(fragCoord);
    if (uIsGrain > 0.5) {
        // Diffuse color boundaries with fine sand-like dithering
        float dither = (grain - 0.5) * 0.22;
        m1 = clamp(m1 + dither * smoothstep(0.0, 0.25, m1) * smoothstep(1.0, 0.75, m1), 0.0, 1.0);
        m2 = clamp(m2 + dither * smoothstep(0.0, 0.25, m2) * smoothstep(1.0, 0.75, m2), 0.0, 1.0);
        m3 = clamp(m3 + dither * smoothstep(0.0, 0.25, m3) * smoothstep(1.0, 0.75, m3), 0.0, 1.0);
    }

    col = mix(col, uColor1.rgb, m1 * 0.88);
    col = mix(col, uColor2.rgb, m2 * 0.92);
    col = mix(col, uColor3.rgb, m3 * 0.68);

    if (uIsGrain > 0.5) {
        // Tactile matte paper / film grain across the surface
        float fineGrain = (hash12(fragCoord * 0.9 + 13.7) - 0.5) * 0.085;
        col = clamp(col + fineGrain, 0.0, 1.0);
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
            drawRect(color = c0)
            val w = size.width
            val h = size.height
            val radius = maxOf(w, h) * 0.72f

            val blobs = listOf(
                c1 to Offset(
                    w * (0.5f + 0.32f * cos(elapsedSec * 0.15f + 1.1f)),
                    h * (0.22f + 0.18f * sin(elapsedSec * 0.19f + 0.4f))
                ),
                c2 to Offset(
                    w * (0.5f + 0.36f * sin(elapsedSec * 0.18f + 2.4f)),
                    h * (0.68f + 0.20f * cos(elapsedSec * 0.14f + 1.7f))
                ),
                c3 to Offset(
                    w * (0.5f + 0.30f * cos(elapsedSec * 0.21f + 4.0f)),
                    h * (0.46f + 0.24f * sin(elapsedSec * 0.16f + 3.1f))
                )
            )

            for ((color, center) in blobs) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.90f), color.copy(alpha = 0f)),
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
                    alpha = 0.11f,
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
        val v = rng.nextInt(88, 168)
        pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp
}
