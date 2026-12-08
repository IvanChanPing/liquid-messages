package dev.liquid.messages

import android.graphics.RenderEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.effect

internal val MessageTailDrop = 6.dp

/**
 * Purpose: consistent soft shadows under the entire control. Invocation: glass, pins, poll and
 * inline actions. Contract: Compose owns the shadow renderer; apply before the face's
 * clip/background. Unlike Backdrop's edge-only shadow, the center is retained so it can show
 * through translucent glass. LocalGlassTuning supplies live blur, opacity and vertical offset;
 * ordinary controls use Controls values, frosted glass uses Menu values. Radius/offset are bounded
 * by the current display extent before native shadow allocation. Visual: defaults retain a 10dp
 * soft black shadow, 3dp below the control. Verification: native API inspected; on-device
 * appearance remains unverified.
 */
@Composable
internal fun Modifier.controlShadow(
    shape: Shape = RoundedCornerShape(50),
    frosted: Boolean = false,
): Modifier {
    val tuning = LocalGlassTuning.current
    val extent = LocalGlassExtent.current
    return dropShadow(
        shape,
        Shadow(
            tuning.value(GlassSetting.ShadowBlur, frosted).coerceAtMost(extent).dp,
            Color.Black.copy(alpha = tuning.value(GlassSetting.ShadowOpacity, frosted)),
            offset =
                DpOffset(
                    0.dp,
                    tuning.value(GlassSetting.ShadowOffset, frosted).coerceAtMost(extent).dp,
                ),
        ),
    )
}

/**
 * Purpose: soften messages passing underneath the floating header. Invocation: sibling above the
 * transcript capture, below header controls. Contract: Backdrop's pinned progressive-blur method
 * owns capture and cached RuntimeShader; Android 13 minimum supports it. Never captures itself or
 * intercepts touches. Visual: 4dp blur fading to clear at the lower edge, with a slight white tint.
 * Verification: adapted from Backdrop 1.0.6 ProgressiveBlurContent; device GPU result unverified.
 */
@Composable
internal fun ScrollEdgeBlur(
    backdrop: Backdrop,
    modifier: Modifier,
    blurRadius: androidx.compose.ui.unit.Dp = 4.dp,
    whiten: Float = 0.08f, // inbox uses a strong wash so rows under the title read as a soft white band (item 7)
) {
    Box(
        modifier.drawPlainBackdrop(
            backdrop = backdrop,
            shape = { RectangleShape },
            effects = {
                blur(blurRadius.toPx())
                if (size != Size.Unspecified && size.height > 0f) {
                    effect(
                        RenderEffect.createRuntimeShaderEffect(
                            obtainRuntimeShader("MessageScrollEdge", ScrollEdgeMask).apply {
                                setFloatUniform("height", size.height)
                                setFloatUniform("whiten", whiten)
                            },
                            "content",
                        )
                    )
                }
            },
        )
    )
}

private const val ScrollEdgeMask =
    """
uniform shader content;
uniform float height;
uniform float whiten;
half4 main(float2 position) {
    float mask = 1.0 - smoothstep(height * 0.35, height, position.y);
    return mix(content.eval(position), half4(1.0), whiten) * mask;
}
"""

/**
 * Purpose: actual curved message tails instead of a shortened rounded corner. Invocation:
 * Incoming/Outgoing backgrounds. Contract: reserve MessageTailDrop below the text's rounded body,
 * not beside it; mirror for incoming and RTL. Grouped messages omit the tail and its extra bottom
 * padding. Geometry clamps to small sizes without mutable state. Visual: 22dp body corners and a
 * small curved tip below the sender-side lower corner, inside the body's horizontal bounds. This
 * follows the supplied reference's downward tail rather than the older side-flared shape.
 * Verification: source/path bounds reviewed; actual one-letter and multiline rendering pending.
 */
internal data class MessageBubbleShape(val outgoing: Boolean, val tail: Boolean = true) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (!tail) return RoundedCornerShape(22.dp).createOutline(size, layoutDirection, density)
        if (size.width <= 0f || size.height <= 0f) return Outline.Generic(Path())
        val tailDrop = minOf(with(density) { MessageTailDrop.toPx() }, size.height / 4f)
        val right = size.width
        val height = size.height - tailDrop
        val radius = minOf(with(density) { 22.dp.toPx() }, height / 2f, right / 2f)
        val corner = radius * 0.55228475f
        val tailOnRight = outgoing == (layoutDirection == LayoutDirection.Ltr)
        fun x(value: Float) = if (tailOnRight) value else size.width - value
        return Outline.Generic(
            Path().apply {
                moveTo(x(radius), 0f)
                lineTo(x(right - radius), 0f)
                cubicTo(x(right - radius + corner), 0f, x(right), radius - corner, x(right), radius)
                lineTo(x(right), height - radius)
                cubicTo(
                    x(right),
                    height - radius * 0.65f,
                    x(right - radius * 0.12f),
                    height - radius * 0.48f,
                    x(right - radius * 0.32f),
                    height - radius * 0.28f,
                )
                cubicTo(
                    x(right - radius * 0.50f),
                    height + tailDrop * 0.15f,
                    x(right - radius * 0.38f),
                    height + tailDrop * 0.80f,
                    x(right - radius * 0.24f),
                    height + tailDrop,
                )
                cubicTo(
                    x(right - radius * 0.55f),
                    height + tailDrop * 0.90f,
                    x(right - radius * 0.90f),
                    height,
                    x(right - radius),
                    height,
                )
                lineTo(x(radius), height)
                cubicTo(
                    x(radius - corner),
                    height,
                    x(0f),
                    height - radius + corner,
                    x(0f),
                    height - radius,
                )
                lineTo(x(0f), radius)
                cubicTo(x(0f), radius - corner, x(radius - corner), 0f, x(radius), 0f)
                close()
            }
        )
    }
}
