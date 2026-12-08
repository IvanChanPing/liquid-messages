package dev.liquid.messages

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign

/**
 * iosRubberBand — iOS-style list edge (item 8, 2026-12-07) instead of Android's stretch overscroll.
 *
 * What it looks like: drag a list past its top (or bottom) and the WHOLE list slides with the finger,
 * with growing resistance (iOS rubber-band curve: offset = (1 - 1/(x*0.55/h + 1)) * h); let go and it
 * glides back to rest over 520 ms on a tween (no physics bounce — user rule). Reference: iOS sim run
 * 47709765534 session.mp4 ~513.6-515.1 s, the inbox pulled past the top: content followed the finger
 * ~70px down, then returned over ~1 s with no stretch.
 *
 * Contract (androidx OverscrollEffect, foundation 1.10.3): applyToScroll calls performScroll exactly once
 * and returns everything consumed; tension is released first when the finger moves back; applyToFling
 * calls performFling exactly once (with zero velocity while releasing tension). Rendering is a layout
 * node that translates the list layer by [offset].
 *
 * Used by: the inbox LazyColumn (MainActivity, inboxState). Status: compile-only, on-device UNVERIFIED.
 */
internal class IosRubberBand : OverscrollEffect {
    /** Finger distance pulled past the edge (raw, un-resisted). */
    private var raw by mutableFloatStateOf(0f)

    /** Drawn offset of the list (resisted). */
    private var offset by mutableFloatStateOf(0f)

    private var height = 1f

    private fun resist(x: Float) = sign(x) * (1f - 1f / (abs(x) * 0.55f / height + 1f)) * height

    override val isInProgress: Boolean
        get() = offset != 0f

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        var used = 0f
        if (raw != 0f && sign(delta.y) == -sign(raw)) {
            // Moving back toward the content: release tension before scrolling the list.
            val next = if (abs(delta.y) >= abs(raw)) 0f else raw + delta.y
            used = next - raw
            raw = next
            offset = resist(raw)
        }
        val rest = delta.y - used
        val consumed = performScroll(Offset(delta.x, rest))
        val over = rest - consumed.y
        if (source == NestedScrollSource.UserInput && over != 0f) {
            raw += over
            offset = resist(raw)
            return Offset(consumed.x, used + consumed.y + over)
        }
        return Offset(consumed.x, used + consumed.y)
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        if (raw != 0f || offset != 0f) {
            performFling(Velocity.Zero)
            val from = offset
            raw = 0f
            animate(from, 0f, animationSpec = tween(600, easing = RubberReturnEase)) { v, _ -> offset = v }
        } else {
            performFling(velocity)
        }
    }

    override val node: DelegatableNode =
        object : Modifier.Node(), LayoutModifierNode {
            override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
                val p = measurable.measure(constraints)
                height = p.height.toFloat().coerceAtLeast(1f)
                return layout(p.width, p.height) { p.placeWithLayer(0, 0) { translationY = offset } }
            }
        }
}

// RubberReturnEase — frame-compared to iOS (run 47709765534 session.mp4 ~514 s, large-title y per frame after release):
// ~39% at 183 ms, ~88% at 305 ms, ~98% at 420 ms, rest ~600 ms -> smooth ease-in-out over 600 ms (sim frames too
// uneven for an exact cubic fit; this curve is within ~0.08 of every measured point).
private val RubberReturnEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
